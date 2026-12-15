package com.c2cpay.payout.vo;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.c2cpay.dictconfig.DictHolder;
import com.c2cpay.member.domain.MemberAccount;
import com.c2cpay.merchant.domain.Merchant;
import com.c2cpay.payout.domain.PayoutOrder;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class PayoutOrderVO {

	private String id;

	private String orderNo;

	private String merchantOrderNo;

	private BigDecimal amount;

	private BigDecimal serviceCharge;
	
	private BigDecimal merchantAgentProfit;

	private String playerAccount;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	private String status;

	private String statusName;

	private String notifyUrl;

	private String noticeStatus;

	private String noticeStatusName;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime noticeTime;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime dealTime;

	private String memberUserName;

	private String memberRealName;

	private String memberWalletAddr;

	private String merchantUserName;

	private String merchantName;

	public static List<PayoutOrderVO> convertFor(List<PayoutOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<PayoutOrderVO> vos = new ArrayList<>();
		for (PayoutOrder po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static PayoutOrderVO convertFor(PayoutOrder po) {
		if (po == null) {
			return null;
		}
		PayoutOrderVO vo = new PayoutOrderVO();
		BeanUtils.copyProperties(po, vo);
		vo.setStatusName(DictHolder.getDictItemName("payoutOrderStatus", vo.getStatus()));
		vo.setNoticeStatusName(DictHolder.getDictItemName("noticeStatus", vo.getNoticeStatus()));
		MemberAccount member = po.getMember();
		if (member != null) {
			vo.setMemberUserName(member.getUserName());
			vo.setMemberRealName(member.getRealName());
			vo.setMemberWalletAddr(member.getWalletAddr());
		}
		Merchant merchant = po.getMerchant();
		if (merchant != null) {
			vo.setMerchantUserName(merchant.getUserName());
			vo.setMerchantName(merchant.getMerchantName());
		}
		return vo;
	}

}
