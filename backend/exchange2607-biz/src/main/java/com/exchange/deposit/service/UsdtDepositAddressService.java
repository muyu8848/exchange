package com.c2cpay.usdtdeposit.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.c2cpay.common.exception.BizException;
import com.c2cpay.common.utils.IdUtils;
import com.c2cpay.constants.Constant;
import com.c2cpay.usdtdeposit.domain.UsdtDepositAddress;
import com.c2cpay.usdtdeposit.domain.UsdtDepositChannel;
import com.c2cpay.usdtdeposit.param.AddUsdtDepositAddressParam;
import com.c2cpay.usdtdeposit.param.BatchImportUsdtDepositAddressParam;
import com.c2cpay.usdtdeposit.param.UsdtDepositAddressQueryCondParam;
import com.c2cpay.usdtdeposit.repo.UsdtDepositAddressRepo;
import com.c2cpay.usdtdeposit.repo.UsdtDepositChannelRepo;
import com.c2cpay.usdtdeposit.vo.BatchImportUsdtDepositAddressResultVO;
import com.c2cpay.usdtdeposit.vo.UsdtDepositAddressVO;

import cn.hutool.core.util.StrUtil;

@Validated
@Service
public class UsdtDepositAddressService {

	@Autowired
	private UsdtDepositAddressRepo usdtDepositAddressRepo;

	@Autowired
	private UsdtDepositChannelRepo usdtDepositChannelRepo;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<UsdtDepositAddressVO> findAll(UsdtDepositAddressQueryCondParam param) {
		if (param == null) {
			param = new UsdtDepositAddressQueryCondParam();
		}
		List<UsdtDepositAddress> result = usdtDepositAddressRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime")));
		List<UsdtDepositAddressVO> vos = UsdtDepositAddressVO.convertFor(result);
		enrichChannel(vos);
		return vos;
	}

	private void enrichChannel(List<UsdtDepositAddressVO> vos) {
		if (vos == null || vos.isEmpty()) {
			return;
		}
		List<String> channelIds = vos.stream().map(UsdtDepositAddressVO::getChannelId).filter(StrUtil::isNotBlank)
				.distinct().collect(Collectors.toList());
		if (channelIds.isEmpty()) {
			return;
		}
		Map<String, UsdtDepositChannel> channelMap = new HashMap<>();
		for (UsdtDepositChannel channel : usdtDepositChannelRepo.findAllById(channelIds)) {
			channelMap.put(channel.getId(), channel);
		}
		for (UsdtDepositAddressVO vo : vos) {
			vo.enrichChannel(channelMap.get(vo.getChannelId()));
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void del(@NotBlank String id) {
		UsdtDepositAddress address = usdtDepositAddressRepo.getOne(id);
		if (Constant.USDT充币地址状态_占用中.equals(address.getStatus())) {
			throw new BizException("地址占用中，无法删除");
		}
		address.deleted();
		usdtDepositAddressRepo.save(address);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void add(@Valid AddUsdtDepositAddressParam param) {
		UsdtDepositChannel channel = usdtDepositChannelRepo.getOne(param.getChannelId());
		if (Boolean.TRUE.equals(channel.getDeletedFlag())) {
			throw new BizException("通道不存在");
		}
		if (Constant.USDT充币地址状态_占用中.equals(param.getStatus())) {
			throw new BizException("不能手动设为占用中");
		}
		UsdtDepositAddress exists = usdtDepositAddressRepo
				.findTopByAddressAndDeletedFlagIsFalse(param.getAddress().trim());
		if (exists != null) {
			throw new BizException("地址已存在");
		}
		usdtDepositAddressRepo.save(param.convertToPo());
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public BatchImportUsdtDepositAddressResultVO batchImport(@Valid BatchImportUsdtDepositAddressParam param) {
		UsdtDepositChannel channel = usdtDepositChannelRepo.getOne(param.getChannelId());
		if (Boolean.TRUE.equals(channel.getDeletedFlag())) {
			throw new BizException("通道不存在");
		}
		String[] lines = param.getAddresses().split("\\r?\\n");
		Set<String> seen = new HashSet<>();
		List<UsdtDepositAddress> toSave = new ArrayList<>();
		int skipExistsCount = 0;
		int skipDuplicateCount = 0;
		LocalDateTime now = LocalDateTime.now();
		for (String line : lines) {
			String address = StrUtil.trim(line);
			if (StrUtil.isBlank(address)) {
				continue;
			}
			if (!seen.add(address)) {
				skipDuplicateCount++;
				continue;
			}
			UsdtDepositAddress exists = usdtDepositAddressRepo.findTopByAddressAndDeletedFlagIsFalse(address);
			if (exists != null) {
				skipExistsCount++;
				continue;
			}
			UsdtDepositAddress po = new UsdtDepositAddress();
			po.setId(IdUtils.getId());
			po.setChannelId(channel.getId());
			po.setAddress(address);
			po.setStatus(Constant.USDT充币地址状态_空闲);
			po.setCreateTime(now);
			po.setDeletedFlag(false);
			po.setTotalReceived(java.math.BigDecimal.ZERO);
			toSave.add(po);
		}
		if (toSave.isEmpty()) {
			throw new BizException("没有可导入的地址");
		}
		usdtDepositAddressRepo.saveAll(toSave);
		BatchImportUsdtDepositAddressResultVO result = new BatchImportUsdtDepositAddressResultVO();
		result.setSuccessCount(toSave.size());
		result.setSkipExistsCount(skipExistsCount);
		result.setSkipDuplicateCount(skipDuplicateCount);
		return result;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void release(@NotBlank String id) {
		UsdtDepositAddress address = usdtDepositAddressRepo.getOne(id);
		if (!Constant.USDT充币地址状态_占用中.equals(address.getStatus())) {
			throw new BizException("仅占用中的地址可释放");
		}
		address.setStatus(Constant.USDT充币地址状态_空闲);
		address.setCurrentOrderId(null);
		usdtDepositAddressRepo.save(address);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void disable(@NotBlank String id) {
		UsdtDepositAddress address = usdtDepositAddressRepo.getOne(id);
		if (!Constant.USDT充币地址状态_空闲.equals(address.getStatus())) {
			throw new BizException("仅空闲地址可停用");
		}
		address.setStatus(Constant.USDT充币地址状态_停用);
		usdtDepositAddressRepo.save(address);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void enable(@NotBlank String id) {
		UsdtDepositAddress address = usdtDepositAddressRepo.getOne(id);
		if (!Constant.USDT充币地址状态_停用.equals(address.getStatus())) {
			throw new BizException("仅停用地址可启用");
		}
		address.setStatus(Constant.USDT充币地址状态_空闲);
		usdtDepositAddressRepo.save(address);
	}

}
