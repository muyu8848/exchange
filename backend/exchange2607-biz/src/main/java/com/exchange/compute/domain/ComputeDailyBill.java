package com.aicompute.compute.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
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
import javax.persistence.UniqueConstraint;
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
 * 主机日结账单：日净收益 = 租金 − 电费 − 托管费，再把净收益按「扣到 0 为止 + 欠款优先抵扣」落到会员余额。
 */
@Getter
@Setter
@Entity
@Table(name = "compute_daily_bill",
		uniqueConstraints = @UniqueConstraint(name = "uk_compute_daily_bill_order_day", columnNames = { "order_id",
				"bill_day" }))
@DynamicInsert(true)
@DynamicUpdate(true)
public class ComputeDailyBill implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id", length = 32)
	private String id;

	@Column(name = "member_account_id", length = 32)
	private String memberAccountId;

	@NotFound(action = NotFoundAction.IGNORE)
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "member_account_id", updatable = false, insertable = false, foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT))
	private MemberAccount memberAccount;

	@Column(name = "order_id", length = 32)
	private String orderId;

	/** 记账时的主机订单号快照 */
	@Column(name = "order_no", length = 64)
	private String orderNo;

	/** 账单日期 */
	@Column(name = "bill_day")
	private LocalDate billDay;

	/** 当日出租时长（小时，两位小数） */
	@Column(precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal hours;

	/** 记账时的出租单价快照（元/小时） */
	@Column(name = "hourly_rate", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal hourlyRate;

	/** 租金收入（元） */
	@Column(precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal rent;

	/** 运行电费（元） */
	@Column(precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal electricity;

	/** 托管费（元） */
	@Column(precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal fee;

	/** 日净收益（元，可为负） */
	@Column(name = "net_amount", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal netAmount;

	/** 实际余额变动（元，可为负；正数为入账、负数为扣款） */
	@Column(name = "balance_change", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal balanceChange;

	/** 欠款变动（元；正数为新增欠款、负数为抵扣欠款） */
	@Column(name = "debt_change", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal debtChange;

	private LocalDateTime createTime;

	@Version
	private Long version;

}
