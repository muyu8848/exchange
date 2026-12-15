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
 * 主机订单：平台购机（source=PLATFORM）或自有主机托管（source=SELF）。
 * <p>
 * 价格与租金为下单时快照；自有主机额外记录登记信息，平台购机为 null。
 */
@Getter
@Setter
@Entity
@Table(name = "compute_host_order")
@DynamicInsert(true)
@DynamicUpdate(true)
public class ComputeHostOrder implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id", length = 32)
	private String id;

	@Column(name = "order_no", length = 64)
	private String orderNo;

	@Column(name = "member_account_id", length = 32)
	private String memberAccountId;

	@NotFound(action = NotFoundAction.IGNORE)
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "member_account_id", updatable = false, insertable = false, foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT))
	private MemberAccount memberAccount;

	@Column(name = "model_id", length = 32)
	private String modelId;

	/** 订单来源：PLATFORM-平台购机 SELF-自有主机 */
	private String source;

	/** 订单状态：TO_RENT / RENTING / PAUSED / RETURNED */
	private String status;

	/** 购机价快照（元/台），自有主机为登记成本，可为 0 */
	@Column(precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal price;

	/** 出租单价快照（元/小时） */
	@Column(name = "hourly_rate", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal hourlyRate;

	/** 托管日费快照（元/天），平台购机取机型日费，自有主机按计费配置计算 */
	@Column(name = "daily_fee", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal dailyFee;

	/** 整机运行功率快照（kW），用于日结电费 */
	@Column(name = "power_kw", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal powerKw;

	/** 出租率快照（%），日结按 24h × 出租率 计算时长 */
	@Column(name = "usage_percent")
	private Integer usagePercent;

	/** 日结欠款（元）：净收益为负且余额不足时累积，后续收益优先抵扣 */
	@Column(name = "debt_amount", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal debtAmount = BigDecimal.ZERO;

	/** 自有主机别名 */
	@Column(name = "own_alias", length = 64)
	private String ownAlias;

	@Column(name = "own_gpu", length = 64)
	private String ownGpu;

	@Column(name = "own_card_count")
	private Integer ownCardCount;

	@Column(name = "own_vram_gb")
	private Integer ownVramGb;

	@Column(name = "own_power_kw", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal ownPowerKw;

	@Column(name = "own_daily_fee", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal ownDailyFee;

	/** 自有托管关联的申请 id；平台购机为空 */
	@Column(name = "application_id", length = 32)
	private String applicationId;

	/** 退租时间 */
	@Column(name = "returned_time")
	private LocalDateTime returnedTime;

	/** 退租退款金额（元） */
	@Column(name = "return_refund", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal returnRefund;

	private LocalDateTime createTime;

	private LocalDateTime updateTime;

	private Boolean deletedFlag;

	@Version
	private Long version;

}
