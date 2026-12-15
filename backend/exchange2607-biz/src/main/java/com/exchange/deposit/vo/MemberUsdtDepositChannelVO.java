package com.c2cpay.usdtdeposit.vo;

import java.math.BigDecimal;

import org.springframework.beans.BeanUtils;

import com.c2cpay.dictconfig.DictHolder;
import com.c2cpay.usdtdeposit.domain.UsdtDepositChannel;

import lombok.Data;

@Data
public class MemberUsdtDepositChannelVO {

	private String id;

	private String chainTypeName;

	private BigDecimal actualExchangeRate;

	private BigDecimal feeRate;

	private BigDecimal minAmount;

	private BigDecimal maxAmount;

	private Boolean available;

	public static MemberUsdtDepositChannelVO convertFor(UsdtDepositChannel po) {
		if (po == null) {
			return null;
		}
		MemberUsdtDepositChannelVO vo = new MemberUsdtDepositChannelVO();
		BeanUtils.copyProperties(po, vo);
		vo.setChainTypeName(DictHolder.getDictItemName("usdtDepositChainType", po.getChainType()));
		return vo;
	}

}
