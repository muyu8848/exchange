package com.aicompute.compute.param;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import lombok.Data;

/**
 * 后台维护算力计费参数。金额字段统一用「元」字符串。
 */
@Data
public class UpdateComputeBillingConfigParam {

	/** 电价（元/度） */
	@NotBlank
	private String electricityPrice;

	/** 默认出租率（%） */
	@NotNull
	@Min(0)
	@Max(100)
	private Integer defaultUsagePercent;

	/** 托管基础费（元/天） */
	@NotBlank
	private String hostingBaseFee;

	/** 托管费：每张显卡每天（元） */
	@NotBlank
	private String hostingCardFee;

	/** 平台购机退租退款比例（%） */
	@NotNull
	@Min(0)
	@Max(100)
	private Integer returnRefundPercent;

}
