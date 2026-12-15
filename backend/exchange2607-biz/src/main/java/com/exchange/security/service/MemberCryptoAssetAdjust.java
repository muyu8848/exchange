package com.exchange.member.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.exchange.common.exception.BizException;
import com.exchange.member.domain.MemberAsset;
import com.exchange.member.repo.MemberAssetRepo;

import cn.hutool.core.util.NumberUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class MemberCryptoAssetAdjust {

	@Autowired
	private MemberAssetRepo memberCryptoAssetRepo;

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public Double addAvailableBalance(String id, String cryptoCode, double amount) {
		for (int i = 0; i < 4; i++) {
			Double oldBalance = memberCryptoAssetRepo.findAvailableBalance(id, cryptoCode);
			if (oldBalance == null) {
				memberCryptoAssetRepo.save(MemberAsset.build(id, cryptoCode));
				oldBalance = 0d;
			}
			double newBalance = NumberUtil.round(oldBalance + amount, 4).doubleValue();
			Integer changeCount = memberCryptoAssetRepo.updateAvailableBalance(id, cryptoCode, oldBalance, newBalance);
			if (changeCount == 1) {
				return oldBalance;
			}
			if (i > 0) {
				log.warn("并发增加余额,账号id为:{},币种为:{},重试次数:{}", id, cryptoCode, i);
			}
		}
		throw new BizException("系统繁忙");
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public Double reduceAvailableBalance(String id, String cryptoCode, double amount) {
		for (int i = 0; i < 4; i++) {
			Double oldBalance = memberCryptoAssetRepo.findAvailableBalance(id, cryptoCode);
			if (oldBalance == null) {
				log.warn("未知的币种,账号id为:{},币种为:{}", id, cryptoCode);
				throw new BizException("未知的币种," + cryptoCode);
			}
			double newBalance = NumberUtil.round(oldBalance - amount, 4).doubleValue();
			if (newBalance < 0) {
				throw new BizException("余额不足");
			}
			Integer changeCount = memberCryptoAssetRepo.updateAvailableBalance(id, cryptoCode, oldBalance, newBalance);
			if (changeCount == 1) {
				return oldBalance;
			}
			if (i > 0) {
				log.warn("并发减少余额,账号id为:{},币种为:{},重试次数:{}", id, cryptoCode, i);
			}
		}
		throw new BizException("系统繁忙");
	}

}
