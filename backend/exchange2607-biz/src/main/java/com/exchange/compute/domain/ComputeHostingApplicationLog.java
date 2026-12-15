package com.aicompute.compute.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import lombok.Getter;
import lombok.Setter;

/**
 * 托管申请流转日志：记录每次阶段变更与操作方，供客户端的申请详情时间线展示。
 */
@Getter
@Setter
@Entity
@Table(name = "compute_hosting_application_log")
@DynamicInsert(true)
@DynamicUpdate(true)
public class ComputeHostingApplicationLog implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id", length = 32)
	private String id;

	@Column(name = "application_id", length = 32)
	private String applicationId;

	/** 变更前阶段，首个节点（提交申请）为空 */
	@Column(name = "from_stage", length = 16)
	private String fromStage;

	/** 变更后阶段 */
	@Column(name = "to_stage", length = 16)
	private String toStage;

	/** 操作方：MEMBER-会员 ADMIN-后台 */
	@Column(name = "operator_type", length = 16)
	private String operatorType;

	/** 操作备注（审核意见、退托原因等） */
	@Column(length = 255)
	private String remark;

	private LocalDateTime createTime;

}
