package com.c2cpay.usdtdeposit.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.c2cpay.dictconfig.DictHolder;
import com.c2cpay.usdtdeposit.domain.UsdtDepositChannel;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class UsdtDepositChannelVO {

	private String id;

	private String chainType;

	private String chainTypeName;

	private BigDecimal floatRate;

	private BigDecimal actualExchangeRate;

	private Integer orderExpireMinutes;

	private BigDecimal feeRate;

	private String addressExplorerUrlTemplate;

	private BigDecimal minAmount;

	private BigDecimal maxAmount;

	private Integer sortNum;

	private String status;

	private String statusName;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime latelyUpdateTime;

	private Long idleAddressCount;

	public static List<UsdtDepositChannelVO> convertFor(List<UsdtDepositChannel> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<UsdtDepositChannelVO> vos = new ArrayList<>();
		for (UsdtDepositChannel po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static UsdtDepositChannelVO convertFor(UsdtDepositChannel po) {
		if (po == null) {
			return null;
		}
		UsdtDepositChannelVO vo = new UsdtDepositChannelVO();
		BeanUtils.copyProperties(po, vo);
		vo.setStatusName(DictHolder.getDictItemName("enableStatus", vo.getStatus()));
		vo.setChainTypeName(DictHolder.getDictItemName("usdtDepositChainType", vo.getChainType()));
		return vo;
	}

}
