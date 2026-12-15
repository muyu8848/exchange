package com.aicompute.compute.vo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.aicompute.common.utils.AmountUtils;
import com.aicompute.compute.domain.ComputeHostOrder;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

/**
 * 主机订单视图：金额字段为「元」字符串。
 */
@Data
public class ComputeHostOrderVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String id;

	private String orderNo;

	private String modelId;

	/** 机型名称（详情核对用） */
	private String modelName;

	/** PLATFORM-平台购机 SELF-自有主机 */
	private String source;

	/** TO_RENT / RENTING / PAUSED / RETURNED */
	private String status;

	/** 购机价快照（元/台） */
	private String price;

	/** 出租单价（元/小时） */
	private String hourlyRate;

	/** 托管日费（元/天） */
	private String dailyFee;

	private BigDecimal powerKw;

	private Integer usagePercent;

	/** 日结欠款（元） */
	private String debtAmount;

	private String ownAlias;

	private String ownGpu;

	private Integer ownCardCount;

	private Integer ownVramGb;

	private BigDecimal ownPowerKw;

	/** 自有主机托管日费（元/天） */
	private String ownDailyFee;

	/** 自有托管关联的申请 */
	private String applicationId;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime returnedTime;

	/** 退租实退金额（元） */
	private String returnRefund;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	/** 会员信息（后台列表核对用） */
	private String memberAccountId;

	private Long memberUid;

	private String memberUserName;

	public static List<ComputeHostOrderVO> convertFor(List<ComputeHostOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ComputeHostOrderVO> vos = new ArrayList<>();
		for (ComputeHostOrder po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static ComputeHostOrderVO convertFor(ComputeHostOrder po) {
		if (po == null) {
			return null;
		}
		ComputeHostOrderVO vo = new ComputeHostOrderVO();
		BeanUtils.copyProperties(po, vo);
		vo.setPrice(AmountUtils.toYuan(po.getPrice()));
		vo.setHourlyRate(AmountUtils.toYuan(po.getHourlyRate()));
		vo.setDailyFee(AmountUtils.toYuan(po.getDailyFee()));
		vo.setDebtAmount(AmountUtils.toYuan(po.getDebtAmount()));
		vo.setOwnDailyFee(AmountUtils.toYuan(po.getOwnDailyFee()));
		vo.setReturnRefund(AmountUtils.toYuan(po.getReturnRefund()));
		if (po.getMemberAccount() != null) {
			vo.setMemberUid(po.getMemberAccount().getUid());
			vo.setMemberUserName(po.getMemberAccount().getUserName());
		}
		return vo;
	}

}
