package com.aicompute.compute.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.ConstraintMode;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.ForeignKey;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.Version;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

import com.aicompute.constants.Constant;
import com.aicompute.member.domain.MemberAccount;

import lombok.Getter;
import lombok.Setter;

/**
 * 自有主机托管申请：审核 → 交接 → 上架 → 已托管；已托管时生成一台 source=SELF 的主机订单。
 * <p>
 * 审核驳回、会员撤回或退托后结束；已托管先提交退托申请，后台确认后才退托。
 */
@Getter
@Setter
@Entity
@Table(name = "compute_hosting_application")
@DynamicInsert(true)
@DynamicUpdate(true)
public class ComputeHostingApplication implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id", length = 32)
	private String id;

	/** 申请单号（如 TG-0001，按会员内序号） */
	@Column(name = "ref_no", length = 32)
	private String refNo;

	@Column(name = "member_account_id", length = 32)
	private String memberAccountId;

	@NotFound(action = NotFoundAction.IGNORE)
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "member_account_id", updatable = false, insertable = false, foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT))
	private MemberAccount memberAccount;

	/** 参考机型（仅用于示意图与默认参数） */
	@Column(name = "model_id", length = 32)
	private String modelId;

	/** 设备名称，同一会员未结束的申请内不可重复 */
	private String alias;

	private String gpu;

	@Column(name = "card_count")
	private Integer cardCount;

	@Column(name = "vram_gb")
	private Integer vramGb;

	@Column(name = "cpu_cores")
	private Integer cpuCores;

	@Column(name = "ram_gb")
	private Integer ramGb;

	@Column(name = "ssd_tb", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal ssdTb;

	/** 整机运行功率（kW） */
	@Column(name = "power_kw", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal powerKw;

	/** 整机托管日费（元/天），提交时按计费配置计算 */
	@Column(name = "daily_fee", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal dailyFee;

	/** 期望出租单价（元/小时） */
	@Column(name = "hourly_rate", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal hourlyRate;

	/** 预期出租率（%） */
	@Column(name = "usage_percent")
	private Integer usagePercent;

	/** 登记的自有主机购机成本（元），可为 0 */
	@Column(precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal cost;

	/** 托管区域：east / south / southwest */
	private String region;

	/** 阶段：review / handover / listing / hosted / withdrawn / rejected / returned */
	private String stage;

	/** 审核备注（通过或驳回） */
	@Column(name = "audit_remark", length = 255)
	private String auditRemark;

	/** 审核时间 */
	@Column(name = "audit_time")
	private LocalDateTime auditTime;

	/** 撤回或退托时间 */
	@Column(name = "closed_time")
	private LocalDateTime closedTime;

	/** 会员申请退托时间；为空表示未申请退托 */
	@Column(name = "return_apply_time")
	private LocalDateTime returnApplyTime;

	/** 会员退托原因 */
	@Column(name = "return_reason", length = 255)
	private String returnReason;

	/** 退托审核备注 */
	@Column(name = "return_audit_remark", length = 255)
	private String returnAuditRemark;

	/** 退托审核时间 */
	@Column(name = "return_audit_time")
	private LocalDateTime returnAuditTime;

	private LocalDateTime createTime;

	private LocalDateTime updateTime;

	@Version
	private Long version;

}
