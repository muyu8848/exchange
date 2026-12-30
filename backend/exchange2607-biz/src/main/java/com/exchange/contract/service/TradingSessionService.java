package com.exchange.contract.service;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.exchange.common.exception.BizException;
import com.exchange.common.utils.RedisUtils;
import com.exchange.common.utils.SymbolPriceUtils;
import com.exchange.constants.Constant;
import com.exchange.contract.domain.PerpetualContractSymbol;
import com.exchange.contract.domain.TradingSessionSpecialDay;
import com.exchange.contract.repo.TradingSessionSpecialDayRepo;

import cn.hutool.core.util.StrUtil;

/**
 * 交易时段与行情新鲜度校验。
 * <p>
 * 时段均按美东时间（America/New_York）计算，自动适配夏令时：<br>
 * - CRYPTO_24X7 / TRADFI_24X7：7×24 全天可交易<br>
 * - US_STOCK_REGULAR：周一至周五 09:30–16:00<br>
 * - US_STOCK_EXTENDED：周一至周五 04:00–20:00<br>
 * - METALS_GLOBEX / COMMODITY_GLOBEX：每个交易日从前一自然日 18:00 至当日 17:00<br>
 * <p>
 * 支持通过 trading_session_special_day 覆盖特殊交易日（全天休市 / 提前收盘 / 延迟开盘）。
 */
@Component
public class TradingSessionService {

	/** 美东时区，所有交易时段与特殊交易日时间均按该时区解释 */
	private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");

	/** 美股常规时段默认开盘时间（09:30 ET） */
	private static final LocalTime STOCK_REGULAR_OPEN = LocalTime.of(9, 30);
	/** 美股常规时段默认收盘时间（16:00 ET） */
	private static final LocalTime STOCK_REGULAR_CLOSE = LocalTime.of(16, 0);
	/** 美股扩展时段默认开盘时间（04:00 ET） */
	private static final LocalTime STOCK_EXTENDED_OPEN = LocalTime.of(4, 0);
	/** 美股扩展时段默认收盘时间（20:00 ET） */
	private static final LocalTime STOCK_EXTENDED_CLOSE = LocalTime.of(20, 0);
	/** Globex 交易日默认开盘时间（前一自然日 18:00 ET） */
	private static final LocalTime GLOBEX_SESSION_START = LocalTime.of(18, 0);
	/** Globex 交易日默认收盘时间（交易日当日 17:00 ET） */
	private static final LocalTime GLOBEX_SESSION_CLOSE = LocalTime.of(17, 0);

	/** 特殊交易日本地缓存的兜底过期时间（毫秒），正常情况下由 MQ 广播主动刷新 */
	private static final long SPECIAL_DAY_CACHE_TTL_MILLIS = 60_000L;
	/** 计算下一次开盘时间时向后搜索的最大自然日数 */
	private static final int NEXT_OPEN_SEARCH_DAYS = 64;

	@Autowired
	private TradingSessionSpecialDayRepo specialDayRepo;

	/** 特殊交易日本地缓存，key 为「交易时段模板|美东交易日」 */
	private volatile Map<String, TradingSessionSpecialDay> specialDayCache = Collections.emptyMap();
	/** 特殊交易日缓存最近一次加载时间戳（毫秒），用于 TTL 兜底刷新 */
	private volatile long specialDayCacheLoadedAt = 0L;

	/** 特殊交易日配置变更后主动刷新缓存 */
	public void refreshCache() {
		synchronized (this) {
			reloadSpecialDayCache();
		}
	}

	public String resolveAssetCategory(PerpetualContractSymbol symbol) {
		if (symbol == null || StrUtil.isBlank(symbol.getAssetCategory())) {
			return Constant.资产类别_加密货币;
		}
		return symbol.getAssetCategory();
	}

	public String resolveSessionCode(PerpetualContractSymbol symbol) {
		if (symbol != null && StrUtil.isNotBlank(symbol.getTradingSessionCode())) {
			return symbol.getTradingSessionCode();
		}
		if (Constant.资产类别_加密货币.equals(resolveAssetCategory(symbol))) {
			return Constant.交易时段_加密货币全天;
		}
		return Constant.交易时段_TradFi全天;
	}

	public boolean isSessionOpen(PerpetualContractSymbol symbol) {
		if (symbol == null) {
			return true;
		}
		return isSessionOpen(resolveSessionCode(symbol));
	}

	public boolean isSessionOpen(String sessionCode) {
		return isSessionOpen(sessionCode, Instant.now());
	}

	public boolean isSessionOpen(String sessionCode, Instant now) {
		String code = normalizeSessionCode(sessionCode);
		if (!isLimitedSession(code)) {
			return true;
		}
		LocalDate etDate = now.atZone(NEW_YORK).toLocalDate();
		for (LocalDate tradeDate = etDate.minusDays(1); !tradeDate.isAfter(etDate.plusDays(1)); tradeDate = tradeDate
				.plusDays(1)) {
			SessionWindow window = resolveSessionWindow(code, tradeDate);
			if (window != null && window.contains(now)) {
				return true;
			}
		}
		return false;
	}

	/** 下一次开盘时间（美东计算后转为服务器本地时间）；24×7 或交易中返回 null */
	public LocalDateTime nextOpenTime(String sessionCode) {
		Instant nextOpenInstant = nextOpenInstant(sessionCode, Instant.now());
		if (nextOpenInstant == null) {
			return null;
		}
		return LocalDateTime.ofInstant(nextOpenInstant, ZoneId.systemDefault());
	}

	/** 距下一次开盘的毫秒数；24×7 或交易中返回 null */
	public Long millisUntilNextOpen(String sessionCode) {
		Instant now = Instant.now();
		Instant nextOpenInstant = nextOpenInstant(sessionCode, now);
		if (nextOpenInstant == null) {
			return null;
		}
		return Math.max(0L, Duration.between(now, nextOpenInstant).toMillis());
	}

	/** 下一次开盘时刻（瞬时），24×7 或交易中返回 null */
	public Instant nextOpenInstant(String sessionCode, Instant now) {
		String code = normalizeSessionCode(sessionCode);
		if (!isLimitedSession(code)) {
			return null;
		}
		if (isSessionOpen(code, now)) {
			return null;
		}
		LocalDate etDate = now.atZone(NEW_YORK).toLocalDate();
		LocalDate searchStart = etDate.minusDays(1);
		for (int i = 0; i < NEXT_OPEN_SEARCH_DAYS; i++) {
			LocalDate tradeDate = searchStart.plusDays(i);
			SessionWindow window = resolveSessionWindow(code, tradeDate);
			if (window != null && window.start.isAfter(now)) {
				return window.start;
			}
		}
		return null;
	}

	/**
	 * 解析某个交易日的有效交易时段。
	 * <ul>
	 * <li>美股模板：tradeDate 当日开盘至收盘；</li>
	 * <li>Globex 模板：tradeDate 为 CME 交易日，默认从前一自然日 18:00 至当日 17:00，
	 * 若配置 openTime 则改为当日 openTime 开盘（延迟开盘）。</li>
	 * </ul>
	 */
	private SessionWindow resolveSessionWindow(String code, LocalDate tradeDate) {
		if (!isWeekday(tradeDate)) {
			return null;
		}
		TradingSessionSpecialDay special = getSpecialDay(code, tradeDate);
		if (special != null && Constant.特殊交易日类型_全天休市.equals(special.getSpecialType())) {
			return null;
		}
		ZonedDateTime start;
		ZonedDateTime end;
		if (isStockSession(code)) {
			LocalTime baseOpen = Constant.交易时段_美股常规.equals(code) ? STOCK_REGULAR_OPEN : STOCK_EXTENDED_OPEN;
			LocalTime baseClose = Constant.交易时段_美股常规.equals(code) ? STOCK_REGULAR_CLOSE : STOCK_EXTENDED_CLOSE;
			LocalTime openTime = special != null && special.getOpenTime() != null
					? normalizeToMinute(special.getOpenTime())
					: baseOpen;
			LocalTime closeTime = special != null && special.getCloseTime() != null
					? normalizeToMinute(special.getCloseTime())
					: baseClose;
			start = ZonedDateTime.of(tradeDate, openTime, NEW_YORK);
			end = ZonedDateTime.of(tradeDate, closeTime, NEW_YORK);
		} else {
			LocalTime closeTime = special != null && special.getCloseTime() != null
					? normalizeToMinute(special.getCloseTime())
					: GLOBEX_SESSION_CLOSE;
			if (special != null && special.getOpenTime() != null) {
				start = ZonedDateTime.of(tradeDate, normalizeToMinute(special.getOpenTime()), NEW_YORK);
			} else {
				start = ZonedDateTime.of(tradeDate.minusDays(1), GLOBEX_SESSION_START, NEW_YORK);
			}
			end = ZonedDateTime.of(tradeDate, closeTime, NEW_YORK);
		}
		if (!start.toInstant().isBefore(end.toInstant())) {
			return null;
		}
		return new SessionWindow(start.toInstant(), end.toInstant());
	}

	/** 特殊时段统一按分钟生效 */
	private LocalTime normalizeToMinute(LocalTime time) {
		return time.withSecond(0).withNano(0);
	}

	private TradingSessionSpecialDay getSpecialDay(String code, LocalDate tradeDate) {
		Map<String, TradingSessionSpecialDay> cache = getSpecialDayCache();
		return cache.get(cacheKey(code, tradeDate));
	}

	private Map<String, TradingSessionSpecialDay> getSpecialDayCache() {
		long now = System.currentTimeMillis();
		if (specialDayCacheLoadedAt == 0L || now - specialDayCacheLoadedAt > SPECIAL_DAY_CACHE_TTL_MILLIS) {
			synchronized (this) {
				if (specialDayCacheLoadedAt == 0L
						|| System.currentTimeMillis() - specialDayCacheLoadedAt > SPECIAL_DAY_CACHE_TTL_MILLIS) {
					reloadSpecialDayCache();
				}
			}
		}
		return specialDayCache;
	}

	private void reloadSpecialDayCache() {
		Map<String, TradingSessionSpecialDay> map = new HashMap<>();
		for (TradingSessionSpecialDay po : specialDayRepo.findAll()) {
			if (StrUtil.isBlank(po.getTradingSessionCode()) || po.getTradeDate() == null) {
				continue;
			}
			map.put(cacheKey(po.getTradingSessionCode(), po.getTradeDate()), po);
		}
		specialDayCache = map;
		specialDayCacheLoadedAt = System.currentTimeMillis();
	}

	private String cacheKey(String code, LocalDate tradeDate) {
		return code + "|" + tradeDate;
	}

	private String normalizeSessionCode(String sessionCode) {
		String code = StrUtil.isBlank(sessionCode) ? Constant.交易时段_加密货币全天 : sessionCode;
		if (Constant.交易时段_加密货币全天.equals(code) || Constant.交易时段_TradFi全天.equals(code)) {
			return code;
		}
		return code;
	}

	private boolean isStockSession(String code) {
		return Constant.交易时段_美股常规.equals(code) || Constant.交易时段_美股扩展.equals(code);
	}

	private boolean isGlobexSession(String code) {
		return Constant.交易时段_贵金属.equals(code) || Constant.交易时段_大宗商品.equals(code);
	}

	private boolean isLimitedSession(String code) {
		return isStockSession(code) || isGlobexSession(code);
	}

	private boolean isWeekday(LocalDate date) {
		DayOfWeek dayOfWeek = date.getDayOfWeek();
		return dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY;
	}

	/** 当前交易时段未开放时抛出业务异常 */
	public void requireSessionOpen(PerpetualContractSymbol symbol) {
		if (!isSessionOpen(symbol)) {
			throw new BizException("当前交易时段未开放");
		}
	}

	/**
	 * 行情是否新鲜：收盘价与更新时间 Redis 缓存均 60s 过期，WS 断连或停推后自然失效。
	 */
	public boolean hasFreshQuote(PerpetualContractSymbol symbol) {
		if (symbol == null) {
			return false;
		}
		String instId = SymbolPriceUtils.getInstId(Constant.行情业务类型_合约, symbol.getSymbolCode());
		String closePrice = RedisUtils.opsForValueGet(Constant.收盘价 + instId);
		String lastUpdateTime = RedisUtils.opsForValueGet(Constant.最后更新价格时间 + instId);
		return StrUtil.isNotBlank(closePrice) && StrUtil.isNotBlank(lastUpdateTime);
	}

	/** 交易前置校验：交易时段开放且行情新鲜 */
	public void requireTradable(PerpetualContractSymbol symbol) {
		requireSessionOpen(symbol);
		if (!hasFreshQuote(symbol)) {
			throw new BizException("未同步最新币价");
		}
	}

	private static class SessionWindow {

		private final Instant start;

		private final Instant end;

		private SessionWindow(Instant start, Instant end) {
			this.start = start;
			this.end = end;
		}

		private boolean contains(Instant instant) {
			return !instant.isBefore(start) && instant.isBefore(end);
		}
	}

}
