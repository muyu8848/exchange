package com.exchange.contract.service;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.exchange.common.exception.BizException;
import com.exchange.common.vo.PageResult;
import com.exchange.constants.Constant;
import com.exchange.contract.domain.SecondContractCrypto;
import com.exchange.contract.domain.SecondContractPeriodConfig;
import com.exchange.contract.param.AddOrUpdateSecondContractCryptoParam;
import com.exchange.contract.param.SecondContractCryptoQueryCondParam;
import com.exchange.contract.param.SecondContractPeriodConfigParam;
import com.exchange.contract.param.UpdateSecondContractPeriodConfigParam;
import com.exchange.contract.repo.SecondContractCryptoRepo;
import com.exchange.contract.repo.SecondContractPeriodConfigRepo;
import com.exchange.contract.vo.EnableSecondContractCryptoVO;
import com.exchange.contract.vo.SecondContractCryptoVO;
import com.exchange.contract.vo.SecondContractPeriodConfigVO;
import com.zengtengpeng.annotation.Lock;

import cn.hutool.core.util.StrUtil;

@Service
public class SecondContractCryptoService {

	@Autowired
	private SecondContractCryptoRepo secondContractCryptoRepo;

	@Autowired
	private SecondContractPeriodConfigRepo secondContractPeriodConfigRepo;

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void copyPeriodConfig(String source, String target) {
		if (source.equals(target)) {
			return;
		}
		List<SecondContractPeriodConfig> oldConfigs = secondContractPeriodConfigRepo
				.findByCryptoCodeOrderByPeriodAsc(target);
		secondContractPeriodConfigRepo.deleteAll(oldConfigs);

		List<SecondContractPeriodConfig> sourceConfigs = secondContractPeriodConfigRepo
				.findByCryptoCodeOrderByPeriodAsc(source);
		for (SecondContractPeriodConfig sourceConfig : sourceConfigs) {
			SecondContractPeriodConfig targetConfig = sourceConfig.copy(target);
			secondContractPeriodConfigRepo.save(targetConfig);
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void updateSecondContractPeriodConfig(UpdateSecondContractPeriodConfigParam param) {
		Set<Integer> periodSet = new HashSet<Integer>();
		for (SecondContractPeriodConfigParam configParam : param.getConfigs()) {
			if (!periodSet.add(configParam.getPeriod())) {
				throw new BizException("周期不能重复");
			}
		}

		List<SecondContractPeriodConfig> oldConfigs = secondContractPeriodConfigRepo
				.findByCryptoCodeOrderByPeriodAsc(param.getCryptoCode());
		secondContractPeriodConfigRepo.deleteAll(oldConfigs);

		for (SecondContractPeriodConfigParam configParam : param.getConfigs()) {
			SecondContractPeriodConfig confiig = configParam.convertToPo(param.getCryptoCode());
			secondContractPeriodConfigRepo.save(confiig);
		}
		SecondContractCrypto crypto = secondContractCryptoRepo
				.findTopByCryptoCodeAndDeletedFlagFalse(param.getCryptoCode());
		crypto.setLastModifyTime(new Date());
		secondContractCryptoRepo.save(crypto);
	}

	@Transactional(readOnly = true)
	public List<SecondContractPeriodConfigVO> findSecondContractPeriodConfig(String cryptoCode) {
		return SecondContractPeriodConfigVO
				.convertFor(secondContractPeriodConfigRepo.findByCryptoCodeOrderByPeriodAsc(cryptoCode));
	}

	@Transactional(readOnly = true)
	public EnableSecondContractCryptoVO findCryptoInfo(String cryptoCode) {
		SecondContractCrypto crypto = secondContractCryptoRepo.findTopByCryptoCodeAndDeletedFlagFalse(cryptoCode);
		return EnableSecondContractCryptoVO.convertFor(crypto);
	}

	@Transactional(readOnly = true)
	public List<EnableSecondContractCryptoVO> findEnableCrypto() {
		SecondContractCryptoQueryCondParam param = new SecondContractCryptoQueryCondParam();
		param.setState(Constant.启用状态_启用);
		List<SecondContractCrypto> result = secondContractCryptoRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.asc("orderNo")));
		return EnableSecondContractCryptoVO.convertFor(result);
	}

	@Transactional(readOnly = true)
	public List<SecondContractCryptoVO> findAllEnableCrypto() {
		SecondContractCryptoQueryCondParam param = new SecondContractCryptoQueryCondParam();
		param.setState(Constant.启用状态_启用);
		List<SecondContractCrypto> result = secondContractCryptoRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.asc("orderNo")));
		return SecondContractCryptoVO.convertFor(result);
	}

	@Transactional(readOnly = true)
	public List<String> findEnableCryptoCode() {
		SecondContractCryptoQueryCondParam param = new SecondContractCryptoQueryCondParam();
		param.setState(Constant.启用状态_启用);
		param.setType(Constant.秒合约产品类型_数字货币);
		List<SecondContractCrypto> result = secondContractCryptoRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.asc("orderNo")));
		return result.stream().map(SecondContractCrypto::getCryptoCode).collect(Collectors.toList());
	}

	@Transactional(readOnly = true)
	public List<SecondContractCryptoVO> findAll() {
		SecondContractCryptoQueryCondParam param = new SecondContractCryptoQueryCondParam();
		List<SecondContractCrypto> result = secondContractCryptoRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.asc("orderNo")));
		return SecondContractCryptoVO.convertFor(result);
	}

	@Transactional(readOnly = true)
	public PageResult<SecondContractCryptoVO> findByPage(SecondContractCryptoQueryCondParam param) {
		Page<SecondContractCrypto> result = secondContractCryptoRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.asc("orderNo"))));
		PageResult<SecondContractCryptoVO> pageResult = new PageResult<>(
				SecondContractCryptoVO.convertFor(result.getContent()), param.getPageNum(), param.getPageSize(),
				result.getTotalElements());
		return pageResult;
	}

	@Transactional(readOnly = true)
	public SecondContractCryptoVO findByCryptoCode(String cryptoCode) {
		return SecondContractCryptoVO
				.convertFor(secondContractCryptoRepo.findTopByCryptoCodeAndDeletedFlagFalse(cryptoCode));
	}

	@Transactional(readOnly = true)
	public SecondContractCryptoVO findById(String id) {
		return SecondContractCryptoVO.convertFor(secondContractCryptoRepo.findById(id).orElse(null));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void del(String id) {
		SecondContractCrypto po = secondContractCryptoRepo.findById(id).orElse(null);
		po.deleted();
		secondContractCryptoRepo.save(po);
	}

	@Lock(keys = "'addOrUpdateSecondContractCrypto' + #param.cryptoCode")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void addOrUpdate(AddOrUpdateSecondContractCryptoParam param) {
		if (StrUtil.isBlank(param.getId())) {
			SecondContractCrypto exist = secondContractCryptoRepo
					.findTopByCryptoCodeAndDeletedFlagFalse(param.getCryptoCode());
			if (exist != null) {
				throw new BizException("币种已存在");
			}

			SecondContractCrypto po = param.convertToPo();
			secondContractCryptoRepo.save(po);
		} else {
			SecondContractCrypto exist = secondContractCryptoRepo
					.findTopByCryptoCodeAndDeletedFlagFalse(param.getCryptoCode());
			if (exist != null && !exist.getId().equals(param.getId())) {
				throw new BizException("币种已存在");
			}

			SecondContractCrypto po = secondContractCryptoRepo.findById(param.getId()).orElse(null);
			BeanUtils.copyProperties(param, po);
			secondContractCryptoRepo.save(po);
		}
	}

}
