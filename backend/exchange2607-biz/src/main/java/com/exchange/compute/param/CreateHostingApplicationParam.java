package com.aicompute.compute.param;

import java.math.BigDecimal;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import lombok.Data;

/**
 * 客户端提交自有主机托管申请参数。金额字段统一用「元」字符串。
 */
@Data
public class CreateHostingApplicationParam {

	/** 服务端注入的当前会员 */
	private String memberAccountId;

	/** 参考机型（仅用于示意图与默认参数） */
	@NotBlank
	private String modelId;

	/** 设备名称，同一会员未结束的申请内不可重复 */
	@NotBlank
	@Size(max = 24)
	private String alias;

	@NotBlank
	@Size(max = 36)
	private String gpu;

	@NotNull
	@Min(1)
	@Max(16)
	private Integer cardCount;

	@NotNull
	@Min(1)
	@Max(1024)
	private Integer vramGb;

	@NotNull
	@Min(1)
	@Max(2048)
	private Integer cpuCores;

	@NotNull
	@Min(1)
	@Max(65536)
	private Integer ramGb;

	@NotNull
	@DecimalMin(value = "0.01")
	@DecimalMax(value = "10000")
	private BigDecimal ssdTb;

	/** 整机运行功率（kW），前端按瓦特输入后换算 */
	@NotNull
	@DecimalMin(value = "0.001")
	@DecimalMax(value = "50")
	private BigDecimal powerKw;

	/** 期望出租单价（元/小时） */
	@NotBlank
	private String hourlyRate;

	/** 预期出租率（%） */
	@NotNull
	@Min(0)
	@Max(100)
	private Integer usagePercent;

	/** 登记的自有主机购机成本（元），为空按 0 处理 */
	private String cost;

	/** 托管区域：east / south / southwest */
	@NotBlank
	private String region;

}
