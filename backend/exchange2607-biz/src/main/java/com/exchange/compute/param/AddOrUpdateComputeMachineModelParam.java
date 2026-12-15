package com.aicompute.compute.param;

import java.math.BigDecimal;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import lombok.Data;

/**
 * 后台新增/修改机型参数。金额字段统一用「元」字符串。
 */
@Data
public class AddOrUpdateComputeMachineModelParam {

	private String id;

	@NotBlank
	private String modelCode;

	@NotBlank
	private String name;

	@NotBlank
	private String gpu;

	/** 机型定位：inference / versatile / training */
	@NotBlank
	private String type;

	@NotNull
	@Min(1)
	private Integer cardCount;

	@NotNull
	@Min(1)
	private Integer vramGb;

	@NotNull
	@Min(1)
	private Integer cpuCores;

	@NotNull
	@Min(1)
	private Integer ramGb;

	@NotNull
	@DecimalMin(value = "0", inclusive = false)
	private BigDecimal ssdTb;

	/** 购机价（元/台） */
	@NotBlank
	private String price;

	/** 出租指导价（元/小时） */
	@NotBlank
	private String hourlyRate;

	/** 整机运行功率（kW） */
	@NotNull
	@DecimalMin(value = "0", inclusive = false)
	private BigDecimal powerKw;

	/** 托管日费（元/天） */
	@NotBlank
	private String dailyFee;

	@NotBlank
	private String useCase;

	/** 机型主图地址，可空；为空时客户端使用内置示意图 */
	@Size(max = 255)
	private String imageUrl;

	private Integer sortNum;

}
