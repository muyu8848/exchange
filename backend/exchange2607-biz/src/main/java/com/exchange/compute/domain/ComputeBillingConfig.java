package com.aicompute.compute.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Version;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import com.aicompute.constants.Constant;

import lombok.Getter;
import lombok.Setter;

/**
 * 算力计费参数（单行配置，主键固定为 default）：电价、默认出租率、托管费、退租退款比例。
 */
@Getter
@Setter
@Entity
@Table(name = "compute_billing_config")
@DynamicInsert(true)
@DynamicUpdate(true)
public class ComputeBillingConfig implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id", length = 32)
	private String id;

	/** 电价（元/度） */
	@Column(name = "electricity_price", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal electricityPrice;

	/** 默认出租率（%），平台购机下单时快照到订单 */
	@Column(name = "default_usage_percent")
	private Integer defaultUsagePercent;

	/** 托管基础费（元/天） */
	@Column(name = "hosting_base_fee", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal hostingBaseFee;

	/** 托管费：每张显卡每天（元） */
	@Column(name = "hosting_card_fee", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal hostingCardFee;

	/** 平台购机退租退款比例（%） */
	@Column(name = "return_refund_percent")
	private Integer returnRefundPercent;

	private LocalDateTime updateTime;

	@Version
	private Long version;

}
