package com.c2cpay.membertransfer.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.c2cpay.membertransfer.domain.MemberTransferOrder;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class AdminMemberTransferOrderVO {

	private String id;

	private String orderNo;

	private BigDecimal amount;

	private BigDecimal fee;

	private String remark;

	private String status;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	private String fromMemberUserName;

	private String fromMemberNickName;

	private String fromMemberRealName;

	private String fromMemberWalletAddr;

	private String toMemberUserName;

	private String toMemberNickName;

	private String toMemberRealName;

	private String toMemberWalletAddr;

	public static List<AdminMemberTransferOrderVO> convertFor(List<MemberTransferOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<AdminMemberTransferOrderVO> vos = new ArrayList<>();
		for (MemberTransferOrder po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static AdminMemberTransferOrderVO convertFor(MemberTransferOrder po) {
		if (po == null) {
			return null;
		}
		AdminMemberTransferOrderVO vo = new AdminMemberTransferOrderVO();
		BeanUtils.copyProperties(po, vo);
		if (po.getFromMember() != null) {
			vo.setFromMemberUserName(po.getFromMember().getUserName());
			vo.setFromMemberNickName(po.getFromMember().getNickName());
			vo.setFromMemberRealName(po.getFromMember().getRealName());
			vo.setFromMemberWalletAddr(po.getFromMember().getWalletAddr());
		}
		if (po.getToMember() != null) {
			vo.setToMemberUserName(po.getToMember().getUserName());
			vo.setToMemberNickName(po.getToMember().getNickName());
			vo.setToMemberRealName(po.getToMember().getRealName());
			vo.setToMemberWalletAddr(po.getToMember().getWalletAddr());
		}
		return vo;
	}

}
