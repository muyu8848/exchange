package com.c2cpay.usdtdeposit.vo;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class UsdtDepositSubtotalVO {

	private Integer orderCount = 0;

	private Integer successCount = 0;

	private BigDecimal usdtAmount = BigDecimal.ZERO;

	private BigDecimal successUsdtAmount = BigDecimal.ZERO;

	private BigDecimal platformAmount = BigDecimal.ZERO;

}
