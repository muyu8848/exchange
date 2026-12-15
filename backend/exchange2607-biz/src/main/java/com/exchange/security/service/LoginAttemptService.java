package com.exchange.security.service;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.exchange.constants.Constant;
import com.exchange.setting.domain.SecuritySetting;
import com.exchange.setting.repo.SecuritySettingRepo;

/**
 * 登录失败计数：计数达到配置阈值后锁定，key 过期自动解锁。
 */
@Service
public class LoginAttemptService {

	@Autowired
	private StringRedisTemplate redisTemplate;

	@Autowired
	private SecuritySettingRepo securitySettingRepo;

	public boolean isIpLocked(String key) {
		SecuritySetting setting = securitySettingRepo.findTopByOrderByLatelyUpdateTime();
		return isLocked(key, setting.getIpLoginFailMaxAttempts() != null ? setting.getIpLoginFailMaxAttempts()
				: Constant.IP登录失败默认次数);
	}

	public boolean isAccountLocked(String key) {
		SecuritySetting setting = securitySettingRepo.findTopByOrderByLatelyUpdateTime();
		return isLocked(key, setting.getAccountLoginFailMaxAttempts() != null ? setting.getAccountLoginFailMaxAttempts()
				: Constant.账号登录失败默认次数);
	}

	public boolean isLocked(String key, int maxAttempts) {
		String value = redisTemplate.opsForValue().get(key);
		if (value == null) {
			return false;
		}
		try {
			return Long.parseLong(value) >= maxAttempts;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	public void recordAccountLoginFailure(String key) {
		SecuritySetting setting = securitySettingRepo.findTopByOrderByLatelyUpdateTime();
		recordFailure(key,
				setting.getAccountLoginFailMaxAttempts() != null ? setting.getAccountLoginFailMaxAttempts()
						: Constant.账号登录失败默认次数,
				setting.getAccountLoginFailLockMinutes() != null ? setting.getAccountLoginFailLockMinutes()
						: Constant.账号登录失败默认锁定分钟);
	}

	public void recordIpLoginFailure(String key) {
		SecuritySetting setting = securitySettingRepo.findTopByOrderByLatelyUpdateTime();
		recordFailure(key,
				setting.getIpLoginFailMaxAttempts() != null ? setting.getIpLoginFailMaxAttempts()
						: Constant.IP登录失败默认次数,
				setting.getIpLoginFailLockMinutes() != null ? setting.getIpLoginFailLockMinutes()
						: Constant.IP登录失败默认锁定分钟);
	}

	/**
	 * 记录一次失败；达到阈值后重置锁定时长。
	 */
	public void recordFailure(String key, int maxAttempts, int lockMinutes) {
		Long count = redisTemplate.opsForValue().increment(key);
		if (count == null) {
			return;
		}
		if (count == 1 || count >= maxAttempts) {
			redisTemplate.expire(key, Duration.ofMinutes(lockMinutes));
		}
	}

	public void clear(String key) {
		redisTemplate.delete(key);
	}
}
