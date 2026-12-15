package com.aicompute.compute.param;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

import lombok.Data;

/**
 * 机型收益测算参数：不传单价或出租率时，取机型出租指导价与计费配置的默认出租率。
 */
@Data
public class PreviewMachineModelProfitParam {

	@NotBlank
	private String modelId;

	/** 测算出租单价（元/小时），为空取机型出租指导价 */
	private String hourlyRate;

	/** 测算出租率（%），为空取计费配置的默认出租率 */
	@Min(0)
	@Max(100)
	private Integer usagePercent;

	/** 目标回本天数，用于反推建议出租价，为空按 365 天 */
	@Min(1)
	@Max(3650)
	private Integer targetPaybackDays;

}
