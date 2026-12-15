package com.aicompute.compute.param;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import lombok.Data;

/**
 * 客户端购机参数。
 */
@Data
public class PurchaseHostOrderParam {

	/** 服务端注入的当前会员 */
	private String memberAccountId;

	@NotBlank
	private String modelId;

	/** 购买台数 1-10 */
	@NotNull
	@Min(1)
	@Max(10)
	private Integer quantity;

	/** 出租单价（元/小时） */
	@NotBlank
	private String hourlyRate;

}
