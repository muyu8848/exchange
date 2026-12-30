package com.exchange.contract.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.exchange.common.exception.BizException;
import com.exchange.common.mq.MqPublisher;
import com.exchange.common.vo.PageResult;
import com.exchange.constants.Constant;
import com.exchange.contract.domain.TradingSessionSpecialDay;
import com.exchange.contract.param.AddOrUpdateTradingSessionSpecialDayParam;
import com.exchange.contract.param.TradingSessionSpecialDayQueryCondParam;
import com.exchange.contract.repo.TradingSessionSpecialDayRepo;
import com.exchange.contract.vo.TradingSessionSpecialDayVO;

import cn.hutool.core.util.StrUtil;

@Validated
@Service
public class TradingSessionSpecialDayService {

	private static final LocalTime STOCK_REGULAR_OPEN = LocalTime.of(9, 30);
	private static final LocalTime STOCK_REGULAR_CLOSE = LocalTime.of(16, 0);
	private static final LocalTime STOCK_EXTENDED_OPEN = LocalTime.of(4, 0);
	private static final LocalTime STOCK_EXTENDED_CLOSE = LocalTime.of(20, 0);
	private static final LocalTime GLOBEX_CLOSE = LocalTime.of(17, 0);

	@Autowired
	private TradingSessionSpecialDayRepo repo;

	@Autowired
	private MqPublisher mqPublisher;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<TradingSessionSpecialDayVO> findByPage(TradingSessionSpecialDayQueryCondParam param) {
		Page<TradingSessionSpecialDay> result = repo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(),
						Sort.by(Sort.Order.asc("tradeDate"), Sort.Order.asc("tradingSessionCode"))));
		return new PageResult<>(TradingSessionSpecialDayVO.convertFor(result.getContent()), param.getPageNum(),
				param.getPageSize(), result.getTotalElements());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public TradingSessionSpecialDayVO findById(@NotBlank String id) {
		return TradingSessionSpecialDayVO.convertFor(getById(id));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void addOrUpdate(@Valid AddOrUpdateTradingSessionSpecialDayParam param) {
		validate(param);
		String code = param.getTradingSessionCode();
		TradingSessionSpecialDay exist = repo.findTopByTradingSessionCodeAndTradeDate(code,
				param.getTradeDate());
		if (exist != null && !exist.getId().equals(param.getId())) {
			throw new BizException("该交易时段在所选交易日已配置");
		}
		if (StrUtil.isBlank(param.getId())) {
			TradingSessionSpecialDay po = param.convertToPo();
			repo.save(po);
		} else {
			TradingSessionSpecialDay po = getById(param.getId());
			TradingSessionSpecialDay converted = param.convertToPo();
			BeanUtils.copyProperties(converted, po, "id", "createTime");
			po.setUpdateTime(LocalDateTime.now());
			repo.save(po);
		}
		mqPublisher.publishAfterCommit(Constant.交易时段日历变更, "refresh");
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void del(@NotBlank String id) {
		TradingSessionSpecialDay po = getById(id);
		repo.delete(po);
		mqPublisher.publishAfterCommit(Constant.交易时段日历变更, "refresh");
	}

	private void validate(AddOrUpdateTradingSessionSpecialDayParam param) {
		String code = param.getTradingSessionCode();
		if (!Arrays.asList(Constant.交易时段集合).contains(code)) {
			throw new BizException("未知的交易时段");
		}
		if (Constant.交易时段_加密货币全天.equals(code) || Constant.交易时段_TradFi全天.equals(code)) {
			throw new BizException("7×24交易时段不支持配置节假日");
		}
		String specialType = param.getSpecialType();
		if (!Arrays.asList(Constant.特殊交易日类型集合).contains(specialType)) {
			throw new BizException("未知的特殊交易日类型");
		}
		if (Constant.特殊交易日类型_全天休市.equals(specialType)) {
			return;
		}
		LocalTime openTime = param.getOpenTime();
		LocalTime closeTime = param.getCloseTime();
		if (Constant.特殊交易日类型_提前收盘.equals(specialType)) {
			validateEarlyClose(code, closeTime);
			return;
		}
		if (Constant.特殊交易日类型_延迟开盘.equals(specialType)) {
			validateLateOpen(code, openTime);
			return;
		}
		validateCustom(code, openTime, closeTime);
	}

	private void validateEarlyClose(String code, LocalTime closeTime) {
		if (closeTime == null) {
			throw new BizException("请填写收盘时间");
		}
		if (isStockSession(code)) {
			LocalTime baseOpen = Constant.交易时段_美股常规.equals(code) ? STOCK_REGULAR_OPEN : STOCK_EXTENDED_OPEN;
			LocalTime baseClose = Constant.交易时段_美股常规.equals(code) ? STOCK_REGULAR_CLOSE : STOCK_EXTENDED_CLOSE;
			if (!closeTime.isAfter(baseOpen)) {
				throw new BizException("收盘时间必须晚于模板默认开盘时间");
			}
			if (closeTime.isAfter(baseClose)) {
				throw new BizException("收盘时间不能晚于模板默认收盘时间");
			}
		} else if (closeTime.equals(LocalTime.MIDNIGHT) || closeTime.isAfter(GLOBEX_CLOSE)) {
			throw new BizException("收盘时间不能晚于模板默认收盘时间");
		}
	}

	private void validateLateOpen(String code, LocalTime openTime) {
		if (openTime == null) {
			throw new BizException("请填写开盘时间");
		}
		if (isStockSession(code)) {
			LocalTime baseOpen = Constant.交易时段_美股常规.equals(code) ? STOCK_REGULAR_OPEN : STOCK_EXTENDED_OPEN;
			LocalTime baseClose = Constant.交易时段_美股常规.equals(code) ? STOCK_REGULAR_CLOSE : STOCK_EXTENDED_CLOSE;
			if (!openTime.isAfter(baseOpen)) {
				throw new BizException("开盘时间必须晚于模板默认开盘时间");
			}
			if (!openTime.isBefore(baseClose)) {
				throw new BizException("开盘时间必须早于收盘时间");
			}
		} else if (!openTime.isBefore(GLOBEX_CLOSE)) {
			throw new BizException("开盘时间必须早于收盘时间");
		}
	}

	private void validateCustom(String code, LocalTime openTime, LocalTime closeTime) {
		if (openTime == null) {
			throw new BizException("请填写开盘时间");
		}
		if (closeTime == null) {
			throw new BizException("请填写收盘时间");
		}
		if (!openTime.isBefore(closeTime)) {
			throw new BizException("开盘时间必须早于收盘时间");
		}
		if (!isStockSession(code) && closeTime.isAfter(GLOBEX_CLOSE)) {
			throw new BizException("收盘时间不能晚于模板默认收盘时间");
		}
	}

	private boolean isStockSession(String code) {
		return Constant.交易时段_美股常规.equals(code) || Constant.交易时段_美股扩展.equals(code);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public TradingSessionSpecialDay getById(@NotBlank String id) {
		return repo.findById(id).orElseThrow(() -> new BizException("特殊交易日记录不存在"));
	}

}
