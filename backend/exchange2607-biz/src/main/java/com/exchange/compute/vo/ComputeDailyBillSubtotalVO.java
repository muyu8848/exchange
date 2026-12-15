package com.aicompute.compute.vo;

import java.io.Serializable;

import lombok.Data;

/**
 * 后台日结账单对账汇总：金额字段为「元」字符串。
 */
@Data
public class ComputeDailyBillSubtotalVO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 账单条数 */
	private Integer billCount = 0;

	/** 租金合计（元） */
	private String rent = "0.00";

	/** 电费合计（元） */
	private String electricity = "0.00";

	/** 托管费合计（元） */
	private String fee = "0.00";

	/** 净收益合计（元，可为负） */
	private String netAmount = "0.00";

	/** 余额变动合计（元） */
	private String balanceChange = "0.00";

	/** 欠款变动合计（元） */
	private String debtChange = "0.00";

}
