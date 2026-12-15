package com.c2cpay.membertransfer.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.c2cpay.membertransfer.domain.MemberTransferOrder;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import lombok.Data;

@Data
public class MemberTransferOrderVO {

	private String id;

	private String orderNo;

	private BigDecimal amount;

	private BigDecimal fee;

	private String remark;

	private String direction;

	private String counterpartyNickName;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<MemberTransferOrderVO> convertFor(List<MemberTransferOrder> pos, String memberId) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<MemberTransferOrderVO> vos = new ArrayList<>();
		for (MemberTransferOrder po : pos) {
			vos.add(convertFor(po, memberId));
		}
		return vos;
	}

	public static MemberTransferOrderVO convertFor(MemberTransferOrder po, String memberId) {
		if (po == null) {
			return null;
		}
		MemberTransferOrderVO vo = new MemberTransferOrderVO();
		BeanUtils.copyProperties(po, vo);
		boolean isOut = memberId.equals(po.getFromMemberId());
		vo.setDirection(isOut ? "out" : "in");
		String nickName = isOut
				? (po.getToMember() != null ? po.getToMember().getNickName() : null)
				: (po.getFromMember() != null ? po.getFromMember().getNickName() : null);
		vo.setCounterpartyNickName(maskNickName(nickName));
		return vo;
	}

	private static String maskNickName(String nickName) {
		if (StrUtil.isBlank(nickName)) {
			return "—";
		}
		if (nickName.length() <= 2) {
			return nickName.charAt(0) + "*";
		}
		return nickName.charAt(0) + "***" + nickName.charAt(nickName.length() - 1);
	}

}
