package com.c2cpay.membertransfer.param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import org.springframework.beans.BeanUtils;

import com.c2cpay.common.utils.IdUtils;
import com.c2cpay.constants.Constant;
import com.c2cpay.membertransfer.domain.MemberTransferOrder;

import lombok.Data;

@Data
public class MemberTransferParam {

	@NotBlank
	private String fromMemberId;

	@NotBlank
	private String toWalletAddr;

	@NotNull
	@DecimalMin(value = "0.01")
	private BigDecimal amount;

	@NotBlank
	private String payPwd;

	private String remark;

	private String googleVerCode;

	public MemberTransferOrder convertToPo(String toMemberId, BigDecimal fee) {
		MemberTransferOrder po = new MemberTransferOrder();
		BeanUtils.copyProperties(this, po);
		po.setId(IdUtils.getId());
		po.setOrderNo(po.getId());
		po.setStatus(Constant.会员转账状态_已完成);
		po.setCreateTime(LocalDateTime.now());
		po.setToMemberId(toMemberId);
		po.setFee(fee);
		return po;
	}

}
