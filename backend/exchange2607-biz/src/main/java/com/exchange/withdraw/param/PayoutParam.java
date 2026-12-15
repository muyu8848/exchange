package com.c2cpay.payout.param;

import java.math.BigDecimal;

import java.time.LocalDateTime;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import org.springframework.beans.BeanUtils;

import com.c2cpay.common.utils.AmountUtils;
import com.c2cpay.common.utils.IdUtils;
import com.c2cpay.constants.Constant;
import com.c2cpay.payout.domain.PayoutOrder;

import cn.hutool.core.util.StrUtil;
import lombok.Data;

@Data
public class PayoutParam {

	@NotBlank
	private String ipAddr;

	@NotBlank
	private String merchantId;

	@NotBlank
	private String walletAddr;

	@NotNull
	@DecimalMin(value = "0", inclusive = false)
	private BigDecimal amount;

	@NotBlank
	private String merchantOrderNo;

	private String playerAccount;

	private String notifyUrl;

	public PayoutOrder convertToPo(String memberId, BigDecimal serviceCharge) {
		PayoutOrder po = new PayoutOrder();
		BeanUtils.copyProperties(this, po);
		po.setId(IdUtils.getId());
		po.setOrderNo(po.getId());
		po.setCreateTime(LocalDateTime.now());
		po.setMemberId(memberId);
		po.setServiceCharge(serviceCharge);
		po.setDealTime(po.getCreateTime());
		po.setStatus(Constant.出款订单状态_已完成);
		po.setNoticeStatus(StrUtil.isBlank(po.getNotifyUrl()) ? Constant.通知状态_无需通知 : Constant.通知状态_未通知);
		return po;
	}

}
