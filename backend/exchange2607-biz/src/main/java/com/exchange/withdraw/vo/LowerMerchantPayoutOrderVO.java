package com.c2cpay.payout.vo;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.c2cpay.dictconfig.DictHolder;
import com.c2cpay.merchant.domain.Merchant;
import com.c2cpay.payout.domain.PayoutOrder;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class LowerMerchantPayoutOrderVO {

	private String id;

	private String orderNo;

	private String merchantOrderNo;

	private BigDecimal amount;

	private BigDecimal myAgentProfit;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime dealTime;

	private String status;

	private String statusName;

	private String merchantUserName;

	private String merchantName;

	public static List<LowerMerchantPayoutOrderVO> convertFor(List<PayoutOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<LowerMerchantPayoutOrderVO> vos = new ArrayList<>();
		for (PayoutOrder po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static LowerMerchantPayoutOrderVO convertFor(PayoutOrder po) {
		if (po == null) {
			return null;
		}
		LowerMerchantPayoutOrderVO vo = new LowerMerchantPayoutOrderVO();
		BeanUtils.copyProperties(po, vo);
		vo.setStatusName(DictHolder.getDictItemName("payoutOrderStatus", vo.getStatus()));
		Merchant merchant = po.getMerchant();
		if (merchant != null) {
			vo.setMerchantUserName(merchant.getUserName());
			vo.setMerchantName(merchant.getMerchantName());
		}
		return vo;
	}

}
