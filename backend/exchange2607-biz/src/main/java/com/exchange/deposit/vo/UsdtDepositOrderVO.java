package com.c2cpay.usdtdeposit.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.c2cpay.dictconfig.DictHolder;
import com.c2cpay.usdtdeposit.domain.UsdtDepositChannel;
import com.c2cpay.usdtdeposit.domain.UsdtDepositOrder;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import lombok.Data;

@Data
public class UsdtDepositOrderVO {

	private String id;

	private String orderNo;

	private String channelId;

	private String chainType;

	private String chainTypeName;

	private String depositAddress;

	private BigDecimal usdtAmount;

	private BigDecimal actualUsdt;

	private BigDecimal exchangeRate;

	private BigDecimal feeRate;

	private BigDecimal fee;

	private BigDecimal platformAmount;

	private String txHash;

	private String fromAddress;

	private String addressExplorerUrlTemplate;

	private String addressExplorerUrl;

	private String status;

	private String statusName;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime expireTime;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime creditTime;

	private String closeReason;

	private Long expireRemainingSeconds;

	public static List<UsdtDepositOrderVO> convertFor(List<UsdtDepositOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<UsdtDepositOrderVO> vos = new ArrayList<>();
		for (UsdtDepositOrder po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static UsdtDepositOrderVO convertFor(UsdtDepositOrder po) {
		if (po == null) {
			return null;
		}
		UsdtDepositOrderVO vo = new UsdtDepositOrderVO();
		BeanUtils.copyProperties(po, vo);
		vo.setStatusName(DictHolder.getDictItemName("usdtDepositOrderStatus", vo.getStatus()));
		vo.setChainTypeName(DictHolder.getDictItemName("usdtDepositChainType", vo.getChainType()));
		if (po.getExpireTime() != null) {
			long seconds = ChronoUnit.SECONDS.between(LocalDateTime.now(), po.getExpireTime());
			vo.setExpireRemainingSeconds(Math.max(0, seconds));
		}
		return vo;
	}

	public void enrichChannel(UsdtDepositChannel channel) {
		if (channel == null) {
			return;
		}
		this.feeRate = channel.getFeeRate();
		this.addressExplorerUrlTemplate = channel.getAddressExplorerUrlTemplate();
		if (StrUtil.isNotBlank(this.addressExplorerUrlTemplate) && StrUtil.isNotBlank(this.depositAddress)) {
			String address = this.depositAddress.trim();
			this.addressExplorerUrl = this.addressExplorerUrlTemplate.trim().replace("{address}", address).replace("{}",
					address);
		}
	}

}
