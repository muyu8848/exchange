package com.exchange.contract.vo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.exchange.contract.domain.TradingSessionSpecialDay;
import com.exchange.dictconfig.DictHolder;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class TradingSessionSpecialDayVO {

	private String id;

	private String tradingSessionCode;

	private String tradingSessionName;

	@JsonFormat(pattern = "yyyy-MM-dd")
	private LocalDate tradeDate;

	private String specialType;

	private String specialTypeName;

	@JsonFormat(pattern = "HH:mm")
	private LocalTime openTime;

	@JsonFormat(pattern = "HH:mm")
	private LocalTime closeTime;

	private String remark;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updateTime;

	public static List<TradingSessionSpecialDayVO> convertFor(List<TradingSessionSpecialDay> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<TradingSessionSpecialDayVO> vos = new ArrayList<>();
		for (TradingSessionSpecialDay po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static TradingSessionSpecialDayVO convertFor(TradingSessionSpecialDay po) {
		if (po == null) {
			return null;
		}
		TradingSessionSpecialDayVO vo = new TradingSessionSpecialDayVO();
		BeanUtils.copyProperties(po, vo);
		vo.setTradingSessionName(DictHolder.getDictItemName("tradingSession", po.getTradingSessionCode()));
		vo.setSpecialTypeName(DictHolder.getDictItemName("tradingSessionSpecialType", po.getSpecialType()));
		return vo;
	}

}
