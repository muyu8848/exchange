package com.aicompute.compute.vo;

import java.io.Serializable;

import lombok.Data;

/**
 * 日结补跑结果。
 */
@Data
public class SettleDailyBillResultVO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 结算日期 yyyy-MM-dd */
	private String day;

	/** 新生成账单数 */
	private int billCount;

	/** 入账合计（元） */
	private String creditAmount;

	/** 扣款合计（元） */
	private String deductAmount;

}
