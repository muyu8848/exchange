package com.c2cpay.usdtdeposit.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.c2cpay.dictconfig.DictHolder;
import com.c2cpay.usdtdeposit.domain.UsdtDepositOrder;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class ExportUsdtDepositOrderDataVO {

	@ExcelProperty("订单号")
	private String orderNo;

	@ExcelProperty("会员账号")
	private String memberUserName;

	@ExcelProperty("会员昵称")
	private String memberNickName;

	@ExcelProperty("链类型")
	private String chainTypeName;

	@ExcelProperty("充币地址")
	private String depositAddress;

	@ExcelProperty("USDT数量")
	private BigDecimal usdtAmount;

	@ExcelProperty("实际USDT")
	private BigDecimal actualUsdt;

	@ExcelProperty("汇率")
	private BigDecimal exchangeRate;

	@ExcelProperty("手续费")
	private BigDecimal fee;

	@ExcelProperty("平台币入账")
	private BigDecimal platformAmount;

	@ExcelProperty("TxHash")
	private String txHash;

	@ExcelProperty("状态")
	private String statusName;

	@ExcelProperty("创建时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	@ExcelProperty("过期时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime expireTime;

	@ExcelProperty("入账时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime creditTime;

	@ExcelProperty("关闭原因")
	private String closeReason;

	public static List<ExportUsdtDepositOrderDataVO> convertFor(List<UsdtDepositOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ExportUsdtDepositOrderDataVO> vos = new ArrayList<>();
		for (UsdtDepositOrder po : pos) {
			ExportUsdtDepositOrderDataVO vo = new ExportUsdtDepositOrderDataVO();
			BeanUtils.copyProperties(po, vo);
			vo.setStatusName(DictHolder.getDictItemName("usdtDepositOrderStatus", po.getStatus()));
			vo.setChainTypeName(DictHolder.getDictItemName("usdtDepositChainType", po.getChainType()));
			if (po.getMember() != null) {
				vo.setMemberUserName(po.getMember().getUserName());
				vo.setMemberNickName(po.getMember().getNickName());
			}
			vos.add(vo);
		}
		return vos;
	}

}
