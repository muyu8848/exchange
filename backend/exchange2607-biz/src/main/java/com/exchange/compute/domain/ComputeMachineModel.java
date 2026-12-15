package com.aicompute.compute.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import javax.persistence.Version;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import com.aicompute.constants.Constant;

import lombok.Getter;
import lombok.Setter;

/**
 * 机型目录：市场页展示的整机型号（含售卖的购机价、出租指导价与托管日费）。
 */
@Getter
@Setter
@Entity
@Table(name = "compute_machine_model", uniqueConstraints = @UniqueConstraint(name = "uk_compute_machine_model_code",
		columnNames = "model_code"))
@DynamicInsert(true)
@DynamicUpdate(true)
public class ComputeMachineModel implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id", length = 32)
	private String id;

	/** 机型编码（业务唯一，如 rtx-4090） */
	@Column(name = "model_code", length = 64)
	private String modelCode;

	/** 品牌型号，不参与翻译 */
	private String name;

	private String gpu;

	/** 机型定位：inference / versatile / training */
	@Column(name = "model_type", length = 16)
	private String modelType;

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

	/** 购机价（元/台） */
	@Column(precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal price;

	/** 出租指导价（元/小时） */
	@Column(name = "hourly_rate", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal hourlyRate;

	/** 整机运行功率（kW） */
	@Column(name = "power_kw", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal powerKw;

	/** 托管日费（元/天） */
	@Column(name = "daily_fee", precision = Constant.算力金额总位数, scale = Constant.算力金额小数位数)
	private BigDecimal dailyFee;

	/** 适用场景码，前端按 locales 渲染 */
	@Column(name = "use_case", length = 32)
	private String useCase;

	/** 机型主图地址，为空时客户端用内置示意图兜底 */
	@Column(name = "image_url", length = 255)
	private String imageUrl;

	/** 上架状态，取值见 Constant.启用状态_启用 / 启用状态_停用 */
	private String status;

	private Integer sortNum;

	private LocalDateTime createTime;

	private LocalDateTime updateTime;

	private Boolean deletedFlag;

	private LocalDateTime deletedTime;

	@Version
	private Long version;

	public void deleted() {
		this.setDeletedFlag(true);
		this.setDeletedTime(LocalDateTime.now());
	}

}
