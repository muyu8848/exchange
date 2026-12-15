package com.aicompute.compute.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.aicompute.common.exception.BizException;
import com.aicompute.common.utils.AmountUtils;
import com.aicompute.compute.domain.ComputeBillingConfig;
import com.aicompute.compute.param.UpdateComputeBillingConfigParam;
import com.aicompute.compute.repo.ComputeBillingConfigRepo;
import com.aicompute.compute.vo.ComputeBillingConfigVO;
import com.aicompute.constants.Constant;

/**
 * 算力计费参数（单行配置）：首次使用时按系统默认值落库，随后由后台维护。
 */
@Validated
@Service
public class ComputeBillingConfigService {

	/** 默认电价（元/度） */
	private static final BigDecimal DEFAULT_ELECTRICITY_PRICE = new BigDecimal("0.85");

	/** 默认出租率（%） */
	private static final int DEFAULT_USAGE_PERCENT = 60;

	/** 默认托管基础费（元/天） */
	private static final BigDecimal DEFAULT_HOSTING_BASE_FEE = new BigDecimal("6.00");

	/** 默认托管费：每张显卡每天（元） */
	private static final BigDecimal DEFAULT_HOSTING_CARD_FEE = new BigDecimal("2.67");

	/** 平台购机默认退租退款比例（%） */
	private static final int DEFAULT_RETURN_REFUND_PERCENT = 90;

	@Autowired
	private ComputeBillingConfigRepo computeBillingConfigRepo;

	/** 读取计费配置，不存在时按默认值初始化 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ComputeBillingConfig getConfig() {
		return computeBillingConfigRepo.findById(Constant.算力计费配置主键).orElseGet(() -> {
			ComputeBillingConfig po = new ComputeBillingConfig();
			po.setId(Constant.算力计费配置主键);
			po.setElectricityPrice(DEFAULT_ELECTRICITY_PRICE);
			po.setDefaultUsagePercent(DEFAULT_USAGE_PERCENT);
			po.setHostingBaseFee(DEFAULT_HOSTING_BASE_FEE);
			po.setHostingCardFee(DEFAULT_HOSTING_CARD_FEE);
			po.setReturnRefundPercent(DEFAULT_RETURN_REFUND_PERCENT);
			po.setUpdateTime(LocalDateTime.now());
			return computeBillingConfigRepo.save(po);
		});
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ComputeBillingConfigVO findConfig() {
		return ComputeBillingConfigVO.convertFor(getConfig());
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void update(@Valid UpdateComputeBillingConfigParam param) {
		BigDecimal electricityPrice = AmountUtils.parseYuan(param.getElectricityPrice(), "电价");
		BigDecimal hostingBaseFee = AmountUtils.parseYuan(param.getHostingBaseFee(), "托管基础费");
		BigDecimal hostingCardFee = AmountUtils.parseYuan(param.getHostingCardFee(), "每卡托管费");
		if (electricityPrice.compareTo(BigDecimal.ZERO) < 0) {
			throw new BizException("电价不能小于0");
		}
		if (hostingBaseFee.compareTo(BigDecimal.ZERO) < 0 || hostingCardFee.compareTo(BigDecimal.ZERO) < 0) {
			throw new BizException("托管费不能小于0");
		}

		ComputeBillingConfig po = getConfig();
		po.setElectricityPrice(electricityPrice);
		po.setDefaultUsagePercent(param.getDefaultUsagePercent());
		po.setHostingBaseFee(hostingBaseFee);
		po.setHostingCardFee(hostingCardFee);
		po.setReturnRefundPercent(param.getReturnRefundPercent());
		po.setUpdateTime(LocalDateTime.now());
		computeBillingConfigRepo.save(po);
	}

}
