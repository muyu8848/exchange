package com.aicompute.compute.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.aicompute.common.utils.AmountUtils;
import com.aicompute.compute.domain.ComputeBillingConfig;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;

/**
 * 算力计费参数视图：金额字段为「元」字符串。
 */
@Data
public class ComputeBillingConfigVO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 电价（元/度） */
	private String electricityPrice;

	/** 默认出租率（%） */
	private Integer defaultUsagePercent;

	/** 托管基础费（元/天） */
	private String hostingBaseFee;

	/** 托管费：每张显卡每天（元） */
	private String hostingCardFee;

	/** 平台购机退租退款比例（%） */
	private Integer returnRefundPercent;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updateTime;

	public static ComputeBillingConfigVO convertFor(ComputeBillingConfig po) {
		if (po == null) {
			return null;
		}
		ComputeBillingConfigVO vo = new ComputeBillingConfigVO();
		vo.setElectricityPrice(AmountUtils.toYuan(po.getElectricityPrice()));
		vo.setDefaultUsagePercent(po.getDefaultUsagePercent());
		vo.setHostingBaseFee(AmountUtils.toYuan(po.getHostingBaseFee()));
		vo.setHostingCardFee(AmountUtils.toYuan(po.getHostingCardFee()));
		vo.setReturnRefundPercent(po.getReturnRefundPercent());
		vo.setUpdateTime(po.getUpdateTime());
		return vo;
	}

}
