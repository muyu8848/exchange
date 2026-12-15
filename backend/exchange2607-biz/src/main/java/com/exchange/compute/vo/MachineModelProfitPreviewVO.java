package com.aicompute.compute.vo;

import java.io.Serializable;
import java.math.BigDecimal;

import lombok.Data;

/**
 * 机型收益测算结果：按「租金 − 电费 − 托管费」测算日净收益，并按目标回本天数反推建议出租价。
 */
@Data
public class MachineModelProfitPreviewVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String modelId;

	private String modelCode;

	private String name;

	/** 购机价（元/台） */
	private String price;

	/** 测算用出租单价（元/小时） */
	private String hourlyRate;

	/** 测算用出租率（%） */
	private Integer usagePercent;

	/** 日出租时长（小时） */
	private BigDecimal hours;

	/** 日租金（元） */
	private String rent;

	/** 日电费（元） */
	private String electricity;

	/** 日托管费（元） */
	private String dailyFee;

	/** 日净收益（元，可为负） */
	private String netAmount;

	/** 年化收益率（%），购机价为 0 时为空 */
	private BigDecimal yieldRate;

	/** 回本天数，日净收益不为正时为空 */
	private Integer paybackDays;

	/** 测算用的目标回本天数 */
	private Integer targetPaybackDays;

	/** 建议出租价（元/小时），购机价或日出租时长为 0 时为空 */
	private String suggestedHourlyRate;

}
