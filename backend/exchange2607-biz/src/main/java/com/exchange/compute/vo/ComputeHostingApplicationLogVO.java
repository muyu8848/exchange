package com.aicompute.compute.vo;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.aicompute.compute.domain.ComputeHostingApplicationLog;
import com.aicompute.constants.Constant;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

/**
 * 托管申请流转日志视图：客户端申请详情的时间线。
 */
@Data
public class ComputeHostingApplicationLogVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String id;

	private String fromStage;

	private String fromStageName;

	private String toStage;

	private String toStageName;

	/** MEMBER-会员 ADMIN-后台 */
	private String operatorType;

	private String remark;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<ComputeHostingApplicationLogVO> convertFor(List<ComputeHostingApplicationLog> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ComputeHostingApplicationLogVO> vos = new ArrayList<>();
		for (ComputeHostingApplicationLog po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static ComputeHostingApplicationLogVO convertFor(ComputeHostingApplicationLog po) {
		if (po == null) {
			return null;
		}
		ComputeHostingApplicationLogVO vo = new ComputeHostingApplicationLogVO();
		BeanUtils.copyProperties(po, vo);
		vo.setFromStageName(getStageName(po.getFromStage()));
		vo.setToStageName(getStageName(po.getToStage()));
		return vo;
	}

	/** 申请阶段中文名；未知阶段返回原值 */
	public static String getStageName(String stage) {
		if (Constant.托管申请阶段_审核中.equals(stage)) {
			return "待审核";
		}
		if (Constant.托管申请阶段_交接中.equals(stage)) {
			return "交接中";
		}
		if (Constant.托管申请阶段_上架中.equals(stage)) {
			return "上架中";
		}
		if (Constant.托管申请阶段_已托管.equals(stage)) {
			return "已托管";
		}
		if (Constant.托管申请阶段_已撤回.equals(stage)) {
			return "已撤回";
		}
		if (Constant.托管申请阶段_已驳回.equals(stage)) {
			return "已驳回";
		}
		if (Constant.托管申请阶段_已退托.equals(stage)) {
			return "已退托";
		}
		return stage;
	}

}
