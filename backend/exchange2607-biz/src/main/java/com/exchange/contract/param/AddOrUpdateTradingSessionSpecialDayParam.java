package com.exchange.contract.param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import org.springframework.beans.BeanUtils;
import org.springframework.format.annotation.DateTimeFormat;

import com.exchange.common.utils.IdUtils;
import com.exchange.constants.Constant;
import com.exchange.contract.domain.TradingSessionSpecialDay;

import cn.hutool.core.util.StrUtil;
import lombok.Data;

@Data
public class AddOrUpdateTradingSessionSpecialDayParam {

	private String id;

	@NotBlank
	private String tradingSessionCode;

	@NotNull
	@DateTimeFormat(pattern = "yyyy-MM-dd")
	private LocalDate tradeDate;

	/** 类型：CLOSED / EARLY_CLOSE / LATE_OPEN / CUSTOM */
	@NotBlank
	private String specialType;

	/** 特殊开盘时间（HH:mm），为空使用模板默认值 */
	@DateTimeFormat(pattern = "HH:mm")
	private LocalTime openTime;

	/** 特殊收盘时间（HH:mm），为空使用模板默认值 */
	@DateTimeFormat(pattern = "HH:mm")
	private LocalTime closeTime;

	private String remark;

	public TradingSessionSpecialDay convertToPo() {
		TradingSessionSpecialDay po = new TradingSessionSpecialDay();
		BeanUtils.copyProperties(this, po);
		if (Constant.特殊交易日类型_全天休市.equals(specialType)) {
			po.setOpenTime(null);
			po.setCloseTime(null);
		} else if (Constant.特殊交易日类型_提前收盘.equals(specialType)) {
			po.setOpenTime(null);
		} else if (Constant.特殊交易日类型_延迟开盘.equals(specialType)) {
			po.setCloseTime(null);
		}
		po.setRemark(StrUtil.trimToNull(remark));
		po.setId(IdUtils.getId());
		LocalDateTime now = LocalDateTime.now();
		po.setCreateTime(now);
		po.setUpdateTime(now);
		return po;
	}

}
