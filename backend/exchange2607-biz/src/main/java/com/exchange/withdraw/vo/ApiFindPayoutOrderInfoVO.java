package com.c2cpay.payout.vo;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class ApiFindPayoutOrderInfoVO {

	private String orderNo;

	private String status;

	private BigDecimal amount;

	public static ApiFindPayoutOrderInfoVO build(String orderNo, String status, BigDecimal amount) {
		ApiFindPayoutOrderInfoVO vo = new ApiFindPayoutOrderInfoVO();
		vo.setOrderNo(orderNo);
		vo.setStatus(status);
		vo.setAmount(amount);
		return vo;
	}

}
