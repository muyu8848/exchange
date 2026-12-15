package com.c2cpay.membertransfer.vo;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class MemberTransferSubtotalVO {

	private BigDecimal amount = BigDecimal.ZERO;

	private BigDecimal fee = BigDecimal.ZERO;

	private Long orderCount = 0L;

}
