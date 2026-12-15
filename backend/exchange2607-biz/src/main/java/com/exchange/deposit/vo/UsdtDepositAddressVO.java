package com.c2cpay.usdtdeposit.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.c2cpay.dictconfig.DictHolder;
import com.c2cpay.usdtdeposit.domain.UsdtDepositAddress;
import com.c2cpay.usdtdeposit.domain.UsdtDepositChannel;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import lombok.Data;

@Data
public class UsdtDepositAddressVO {

	private String id;

	private String channelId;

	private String chainType;

	private String chainTypeName;

	private String address;

	private String status;

	private String statusName;

	private String currentOrderId;

	private BigDecimal totalReceived;

	private String addressExplorerUrl;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime lastUseTime;

	public static List<UsdtDepositAddressVO> convertFor(List<UsdtDepositAddress> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<UsdtDepositAddressVO> vos = new ArrayList<>();
		for (UsdtDepositAddress po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static UsdtDepositAddressVO convertFor(UsdtDepositAddress po) {
		if (po == null) {
			return null;
		}
		UsdtDepositAddressVO vo = new UsdtDepositAddressVO();
		BeanUtils.copyProperties(po, vo);
		vo.setStatusName(DictHolder.getDictItemName("usdtDepositAddressStatus", vo.getStatus()));
		if (po.getChannel() != null) {
			vo.setChainType(po.getChannel().getChainType());
			vo.setChainTypeName(DictHolder.getDictItemName("usdtDepositChainType", po.getChannel().getChainType()));
		}
		return vo;
	}

	public void enrichChannel(UsdtDepositChannel channel) {
		if (channel == null || StrUtil.isBlank(this.address)) {
			return;
		}
		String template = channel.getAddressExplorerUrlTemplate();
		if (StrUtil.isBlank(template)) {
			return;
		}
		String addr = this.address.trim();
		this.addressExplorerUrl = template.trim().replace("{address}", addr).replace("{}", addr);
	}

}
