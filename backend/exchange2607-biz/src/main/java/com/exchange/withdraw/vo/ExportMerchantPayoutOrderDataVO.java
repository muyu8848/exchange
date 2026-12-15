package com.c2cpay.payout.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.c2cpay.member.domain.MemberAccount;
import com.c2cpay.payout.domain.PayoutOrder;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class ExportMerchantPayoutOrderDataVO {

	@ExcelProperty("订单号")
	private String orderNo;

	@ExcelProperty("商户单号")
	private String merchantOrderNo;

	@ExcelProperty("会员账号")
	private String memberUserName;

	@ExcelProperty("钱包地址")
	private String memberWalletAddr;
	
	@ExcelProperty("玩家账号")
	private String playerAccount;

	@ExcelProperty("金额")
	private BigDecimal amount;

	@ExcelProperty("手续费")
	private BigDecimal serviceCharge;

	@ExcelProperty("提交时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<ExportMerchantPayoutOrderDataVO> convertFor(List<PayoutOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ExportMerchantPayoutOrderDataVO> vos = new ArrayList<>();
		for (PayoutOrder po : pos) {
			ExportMerchantPayoutOrderDataVO vo = new ExportMerchantPayoutOrderDataVO();
			BeanUtils.copyProperties(po, vo);
			MemberAccount member = po.getMember();
			if (member != null) {
				vo.setMemberUserName(member.getUserName());
				vo.setMemberWalletAddr(member.getWalletAddr());
			}
			vos.add(vo);
		}
		return vos;
	}

}
