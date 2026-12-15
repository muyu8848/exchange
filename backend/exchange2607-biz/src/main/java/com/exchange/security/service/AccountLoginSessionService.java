package com.exchange.security.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.exchange.common.exception.BizException;
import com.exchange.common.utils.IdUtils;
import com.exchange.common.utils.IpUtils;
import com.exchange.common.vo.PageResult;
import com.exchange.constants.Constant;
import com.exchange.security.domain.AccountLoginSession;
import com.exchange.security.param.AccountLoginSessionQueryCondParam;
import com.exchange.security.repo.AccountLoginSessionRepo;
import com.exchange.security.vo.AccountLoginSessionVO;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Validated
@Service
public class AccountLoginSessionService {

	private static final String ACCESS_REFRESH_KEY = "session:access:refresh:";

	@Autowired
	private AccountLoginSessionRepo accountLoginSessionRepo;

	@Autowired
	private StringRedisTemplate redisTemplate;

	/** 登录时写入会话；token 已存在则更新 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void createSession(Object loginId, String token, SaLoginParameter loginParameter) {
		if (loginId == null || StrUtil.isBlank(token)) {
			return;
		}
		Map<String, Object> extra = loginParameter != null ? loginParameter.getExtraData() : null;
		String accountType = extra != null && extra.get("accountType") != null
				? String.valueOf(extra.get("accountType"))
				: Constant.登录会话账号类型_会员;
		String accountName = extra != null && extra.get("accountName") != null
				? String.valueOf(extra.get("accountName"))
				: null;
		Long accountUid = null;
		if (extra != null && extra.get("accountUid") instanceof Number) {
			accountUid = ((Number) extra.get("accountUid")).longValue();
		}
		String deviceType = loginParameter != null && StrUtil.isNotBlank(loginParameter.getDeviceType())
				? loginParameter.getDeviceType()
				: Constant.登录设备类型_WEB;

		AccountLoginSession session = accountLoginSessionRepo.findByToken(token);
		if (session == null) {
			session = new AccountLoginSession();
			session.setId(IdUtils.getId());
			session.setCreateTime(LocalDateTime.now());
		}
		LocalDateTime now = LocalDateTime.now();
		session.setAccountId(String.valueOf(loginId));
		session.setAccountType(accountType);
		session.setAccountUid(accountUid);
		session.setAccountName(accountName);
		session.setToken(token);
		session.setDeviceType(deviceType);
		session.setIp(resolveIp());
		session.setLoginTime(now);
		session.setLastAccessTime(now);
		session.setStatus(Constant.登录会话状态_在线);
		session.setLogoutTime(null);
		accountLoginSessionRepo.save(session);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void markStatus(String token, String status) {
		AccountLoginSession session = accountLoginSessionRepo.findByToken(token);
		// 只处理在线会话，避免 Service 主动踢出后 listener 再次重复更新
		if (session == null || !Constant.登录会话状态_在线.equals(session.getStatus())) {
			return;
		}
		session.setStatus(status);
		session.setLogoutTime(LocalDateTime.now());
		accountLoginSessionRepo.save(session);
		redisTemplate.delete(ACCESS_REFRESH_KEY + token);
	}

	/** 记录最后访问时间（最后一次调用接口的时间），60 秒节流；事务只在实际更新时开启 */
	public void touchLastAccessTime(String token) {
		try {
			if (StrUtil.isBlank(token)) {
				return;
			}
			String key = ACCESS_REFRESH_KEY + token;
			Boolean first = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(60));
			if (!Boolean.TRUE.equals(first)) {
				return;
			}
			accountLoginSessionRepo.updateLastAccessTime(token, LocalDateTime.now(), Constant.登录会话状态_在线);
		} catch (Exception e) {
			log.error("更新会话最后访问时间失败:{}, err={}", token, e.toString());
		}
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<AccountLoginSessionVO> findByPage(AccountLoginSessionQueryCondParam param) {
		Page<AccountLoginSession> result = accountLoginSessionRepo.findAll(param.buildSpecification(), PageRequest
				.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("lastAccessTime"))));
		List<AccountLoginSessionVO> vos = AccountLoginSessionVO.convertFor(result.getContent());
		return new PageResult<>(vos, param.getPageNum(), param.getPageSize(), result.getTotalElements());
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void kickout(String id, String expectedAccountType) {
		AccountLoginSession session = accountLoginSessionRepo.findById(id).orElseThrow(() -> new BizException("会话不存在"));
		if (!expectedAccountType.equals(session.getAccountType())) {
			throw new BizException("会话不存在");
		}
		if (!Constant.登录会话状态_在线.equals(session.getStatus())) {
			throw new BizException("会话已结束");
		}
		kickoutByToken(session.getToken(), Constant.登录会话状态_已踢出);
	}

	/**
	 * 踢出 token：token 有效时由监听器更新状态；token 已失效（如 Redis 清空）时主动更新。
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void kickoutByToken(String token, String targetStatus) {
		boolean tokenValid = StpUtil.getStpLogic().getTokenLastActiveTime(token) > 0;
		if (!tokenValid) {
			markStatus(token, targetStatus);
			return;
		}
		StpUtil.kickoutByTokenValue(token);
	}

	/**
	 * 记录踢出原因，供 NotLoginException 处理器区分提示文案。
	 * <p>
	 * TTL 10 分钟，覆盖被踢账号的下一次请求；不主动删除，避免前端并发请求只命中一次。
	 */
	public void markKickoutReason(String token, String reason) {
		if (StrUtil.isBlank(token) || StrUtil.isBlank(reason)) {
			return;
		}
		try {
			redisTemplate.opsForValue().set(Constant.强制下线原因缓存key前缀 + token, reason, Duration.ofMinutes(10));
		} catch (Exception e) {
			log.warn("记录强制下线原因失败:{}", token, e);
		}
	}

	private String resolveIp() {
		try {
			ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
					.getRequestAttributes();
			if (attributes == null) {
				return null;
			}
			return IpUtils.getClientIp(attributes.getRequest());
		} catch (Exception e) {
			return null;
		}
	}
}
