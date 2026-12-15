package com.c2cpay.payout.vo;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class PayoutOrderSubtotalVO {

	private Integer orderCount = 0;

	private BigDecimal successAmount = BigDecimal.ZERO;

	private Integer successCount = 0;

	private BigDecimal serviceCharge = BigDecimal.ZERO;
	
	private BigDecimal merchantAgentProfit = BigDecimal.ZERO;

	private Double successRate = 0d;

}
