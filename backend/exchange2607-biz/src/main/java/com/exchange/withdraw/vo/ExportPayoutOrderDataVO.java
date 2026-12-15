package com.c2cpay.payout.vo;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.c2cpay.member.domain.MemberAccount;
import com.c2cpay.merchant.domain.Merchant;
import com.c2cpay.payout.domain.PayoutOrder;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class ExportPayoutOrderDataVO {

	@ExcelProperty("商户号")
	private String merchantUserName;

	@ExcelProperty("商户名称")
	private String merchantName;

	@ExcelProperty("订单号")
	private String orderNo;

	@ExcelProperty("商户单号")
	private String merchantOrderNo;

	@ExcelProperty("会员账号")
	private String memberUserName;

	@ExcelProperty("真实姓名")
	private String memberRealName;

	@ExcelProperty("钱包地址")
	private String memberWalletAddr;
	
	@ExcelProperty("玩家账号")
	private String playerAccount;

	@ExcelProperty("金额")
	private BigDecimal amount;

	@ExcelProperty("手续费")
	private BigDecimal serviceCharge;

	@ExcelProperty("下发时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<ExportPayoutOrderDataVO> convertFor(List<PayoutOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ExportPayoutOrderDataVO> vos = new ArrayList<>();
		for (PayoutOrder po : pos) {
			ExportPayoutOrderDataVO vo = new ExportPayoutOrderDataVO();
			BeanUtils.copyProperties(po, vo);
			MemberAccount member = po.getMember();
			if (member != null) {
				vo.setMemberUserName(member.getUserName());
				vo.setMemberRealName(member.getRealName());
				vo.setMemberWalletAddr(member.getWalletAddr());
			}
			Merchant merchant = po.getMerchant();
			if (merchant != null) {
				vo.setMerchantUserName(merchant.getUserName());
				vo.setMerchantName(merchant.getMerchantName());
			}
			vos.add(vo);
		}
		return vos;
	}

}
