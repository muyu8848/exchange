package com.aicompute.compute.vo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.aicompute.common.utils.AmountUtils;
import com.aicompute.compute.domain.ComputeDailyBill;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

/**
 * 日结账单视图：金额字段为「元」字符串。
 */
@Data
public class ComputeDailyBillVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String id;

	private String orderId;

	private String orderNo;

	/** 账单日期 */
	@JsonFormat(pattern = "yyyy-MM-dd")
	private LocalDate billDay;

	/** 当日出租时长（小时） */
	private BigDecimal hours;

	/** 记账单价（元/小时） */
	private String hourlyRate;

	/** 租金收入（元） */
	private String rent;

	/** 电费（元） */
	private String electricity;

	/** 托管费（元） */
	private String fee;

	/** 日净收益（元，可为负） */
	private String netAmount;

	/** 实际余额变动（元） */
	private String balanceChange;

	/** 欠款变动（元） */
	private String debtChange;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	/** 会员信息（后台列表核对用） */
	private String memberAccountId;

	private Long memberUid;

	private String memberUserName;

	public static List<ComputeDailyBillVO> convertFor(List<ComputeDailyBill> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ComputeDailyBillVO> vos = new ArrayList<>();
		for (ComputeDailyBill po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static ComputeDailyBillVO convertFor(ComputeDailyBill po) {
		if (po == null) {
			return null;
		}
		ComputeDailyBillVO vo = new ComputeDailyBillVO();
		BeanUtils.copyProperties(po, vo);
		vo.setHourlyRate(AmountUtils.toYuan(po.getHourlyRate()));
		vo.setRent(AmountUtils.toYuan(po.getRent()));
		vo.setElectricity(AmountUtils.toYuan(po.getElectricity()));
		vo.setFee(AmountUtils.toYuan(po.getFee()));
		vo.setNetAmount(AmountUtils.toYuan(po.getNetAmount()));
		vo.setBalanceChange(AmountUtils.toYuan(po.getBalanceChange()));
		vo.setDebtChange(AmountUtils.toYuan(po.getDebtChange()));
		if (po.getMemberAccount() != null) {
			vo.setMemberUid(po.getMemberAccount().getUid());
			vo.setMemberUserName(po.getMemberAccount().getUserName());
		}
		return vo;
	}

}
