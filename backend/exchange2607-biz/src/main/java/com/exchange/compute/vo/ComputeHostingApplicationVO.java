package com.aicompute.compute.vo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.aicompute.common.utils.AmountUtils;
import com.aicompute.compute.domain.ComputeHostingApplication;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

/**
 * 托管申请视图：金额字段为「元」字符串。
 */
@Data
public class ComputeHostingApplicationVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String id;

	private String refNo;

	/** review / handover / listing / hosted / withdrawn / rejected / returned */
	private String stage;

	private String modelId;

	private String alias;

	private String gpu;

	private Integer cardCount;

	private Integer vramGb;

	private Integer cpuCores;

	private Integer ramGb;

	private BigDecimal ssdTb;

	private BigDecimal powerKw;

	/** 整机托管日费（元/天） */
	private String dailyFee;

	/** 期望出租单价（元/小时） */
	private String hourlyRate;

	private Integer usagePercent;

	/** 自有主机购机成本（元），可为 0 */
	private String cost;

	private String region;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime closedTime;

	/** 审核备注（通过或驳回） */
	private String auditRemark;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime auditTime;

	/** 会员申请退托时间；为空表示未申请退托 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime returnApplyTime;

	/** 会员退托原因 */
	private String returnReason;

	/** 退托审核备注 */
	private String returnAuditRemark;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime returnAuditTime;

	/** 流转时间线（仅详情返回） */
	private List<ComputeHostingApplicationLogVO> logs;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	/** 会员信息（后台列表核对用） */
	private String memberAccountId;

	private Long memberUid;

	private String memberUserName;

	public static List<ComputeHostingApplicationVO> convertFor(List<ComputeHostingApplication> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ComputeHostingApplicationVO> vos = new ArrayList<>();
		for (ComputeHostingApplication po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static ComputeHostingApplicationVO convertFor(ComputeHostingApplication po) {
		if (po == null) {
			return null;
		}
		ComputeHostingApplicationVO vo = new ComputeHostingApplicationVO();
		BeanUtils.copyProperties(po, vo);
		vo.setDailyFee(AmountUtils.toYuan(po.getDailyFee()));
		vo.setHourlyRate(AmountUtils.toYuan(po.getHourlyRate()));
		vo.setCost(AmountUtils.toYuan(po.getCost()));
		if (po.getMemberAccount() != null) {
			vo.setMemberUid(po.getMemberAccount().getUid());
			vo.setMemberUserName(po.getMemberAccount().getUserName());
		}
		return vo;
	}

}
