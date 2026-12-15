package com.c2cpay.usdtdeposit.vo;

import org.springframework.beans.BeanUtils;

import com.c2cpay.usdtdeposit.domain.UsdtDepositOrder;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminUsdtDepositOrderVO extends UsdtDepositOrderVO {

	private String memberUserName;

	private String memberNickName;

	public static AdminUsdtDepositOrderVO convertFor(UsdtDepositOrder po) {
		if (po == null) {
			return null;
		}
		AdminUsdtDepositOrderVO vo = new AdminUsdtDepositOrderVO();
		BeanUtils.copyProperties(UsdtDepositOrderVO.convertFor(po), vo);
		if (po.getMember() != null) {
			vo.setMemberUserName(po.getMember().getUserName());
			vo.setMemberNickName(po.getMember().getNickName());
		}
		return vo;
	}

}
