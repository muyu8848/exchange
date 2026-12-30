package com.exchange.contract.domain;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import lombok.Getter;
import lombok.Setter;

/**
 * 交易时段特殊交易日（节假日 / 提前收盘 / 延迟开盘）。
 * <p>
 * tradeDate 为美东交易日：美股模板即当日美东日期；Globex 模板为 CME 交易日（前一自然日 18:00 ET 至当日 17:00 ET）。
 */
@Getter
@Setter
@Entity
@Table(name = "trading_session_special_day")
@DynamicInsert(true)
@DynamicUpdate(true)
public class TradingSessionSpecialDay implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id", length = 32)
	private String id;

	@Column(name = "trading_session_code", length = 64)
	private String tradingSessionCode;

	@Column(name = "trade_date")
	private LocalDate tradeDate;

	@Column(name = "special_type", length = 64)
	private String specialType;

	@Column(name = "open_time")
	private LocalTime openTime;

	@Column(name = "close_time")
	private LocalTime closeTime;

	@Column(name = "remark")
	private String remark;

	private LocalDateTime createTime;

	private LocalDateTime updateTime;

}
