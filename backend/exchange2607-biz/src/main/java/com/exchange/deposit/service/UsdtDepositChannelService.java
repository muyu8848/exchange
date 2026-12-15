package com.c2cpay.usdtdeposit.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.c2cpay.common.exception.BizException;
import com.c2cpay.constants.Constant;
import com.c2cpay.setting.repo.UsdtDepositSettingRepo;
import com.c2cpay.usdtdeposit.domain.UsdtDepositChannel;
import com.c2cpay.usdtdeposit.param.AddOrUpdateUsdtDepositChannelParam;
import com.c2cpay.usdtdeposit.param.UsdtDepositChannelQueryCondParam;
import com.c2cpay.usdtdeposit.repo.UsdtDepositAddressRepo;
import com.c2cpay.usdtdeposit.repo.UsdtDepositChannelRepo;
import com.c2cpay.usdtdeposit.vo.MemberUsdtDepositChannelVO;
import com.c2cpay.usdtdeposit.vo.UsdtDepositChannelVO;

import cn.hutool.core.util.StrUtil;

@Validated
@Service
public class UsdtDepositChannelService {

	@Autowired
	private UsdtDepositChannelRepo usdtDepositChannelRepo;

	@Autowired
	private UsdtDepositAddressRepo usdtDepositAddressRepo;

	@Autowired
	private UsdtDepositSettingRepo usdtDepositSettingRepo;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public UsdtDepositChannelVO findById(@NotBlank String id) {
		UsdtDepositChannelVO vo = UsdtDepositChannelVO.convertFor(usdtDepositChannelRepo.getOne(id));
		vo.setIdleAddressCount(usdtDepositAddressRepo.countByChannelIdAndStatusAndDeletedFlagIsFalse(vo.getId(),
				Constant.USDT充币地址状态_空闲));
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<UsdtDepositChannelVO> findAll(UsdtDepositChannelQueryCondParam param) {
		List<UsdtDepositChannel> result = usdtDepositChannelRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.asc("sortNum"), Sort.Order.desc("latelyUpdateTime")));
		List<UsdtDepositChannelVO> vos = new ArrayList<>();
		BigDecimal baseRate = usdtDepositSettingRepo.findTopByOrderByLatelyUpdateTime().getExchangeRate();
		for (UsdtDepositChannel channel : result) {
			UsdtDepositChannelVO vo = UsdtDepositChannelVO.convertFor(channel);
			vo.setIdleAddressCount(usdtDepositAddressRepo
					.countByChannelIdAndStatusAndDeletedFlagIsFalse(channel.getId(), Constant.USDT充币地址状态_空闲));
			vo.setActualExchangeRate(channel.calculateActualRate(baseRate));
			vos.add(vo);
		}
		return vos;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<MemberUsdtDepositChannelVO> findEnabledForMember() {
		UsdtDepositChannelQueryCondParam param = new UsdtDepositChannelQueryCondParam();
		param.setStatus(Constant.启用状态_启用);
		List<UsdtDepositChannel> result = usdtDepositChannelRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.asc("sortNum"), Sort.Order.desc("latelyUpdateTime")));
		BigDecimal baseRate = usdtDepositSettingRepo.findTopByOrderByLatelyUpdateTime().getExchangeRate();
		List<MemberUsdtDepositChannelVO> vos = new ArrayList<>();
		for (UsdtDepositChannel channel : result) {
			MemberUsdtDepositChannelVO vo = MemberUsdtDepositChannelVO.convertFor(channel);
			long idleCount = usdtDepositAddressRepo.countByChannelIdAndStatusAndDeletedFlagIsFalse(channel.getId(),
					Constant.USDT充币地址状态_空闲);
			vo.setAvailable(idleCount > 0);
			vo.setActualExchangeRate(channel.calculateActualRate(baseRate));
			vos.add(vo);
		}
		return vos;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void del(@NotBlank String id) {
		UsdtDepositChannel channel = usdtDepositChannelRepo.getOne(id);
		long inUseCount = usdtDepositAddressRepo.countByChannelIdAndStatusAndDeletedFlagIsFalse(id,
				Constant.USDT充币地址状态_占用中);
		if (inUseCount > 0) {
			throw new BizException("通道下仍有占用中的地址，无法删除");
		}
		channel.deleted();
		usdtDepositChannelRepo.save(channel);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void addOrUpdate(@Valid AddOrUpdateUsdtDepositChannelParam param) {
		if (StrUtil.isBlank(param.getId())) {
			UsdtDepositChannel exists = usdtDepositChannelRepo
					.findTopByChainTypeAndDeletedFlagIsFalse(param.getChainType().trim());
			if (exists != null) {
				throw new BizException("该链类型已配置充币通道");
			}
			usdtDepositChannelRepo.save(param.convertToPo());
			return;
		}
		UsdtDepositChannel channel = usdtDepositChannelRepo.getOne(param.getId());
		UsdtDepositChannel exists = usdtDepositChannelRepo
				.findTopByChainTypeAndDeletedFlagIsFalse(param.getChainType().trim());
		if (exists != null && !exists.getId().equals(channel.getId())) {
			throw new BizException("该链类型已配置充币通道");
		}
		BeanUtils.copyProperties(param, channel);
		channel.setLatelyUpdateTime(LocalDateTime.now());
		usdtDepositChannelRepo.save(channel);
	}

}
