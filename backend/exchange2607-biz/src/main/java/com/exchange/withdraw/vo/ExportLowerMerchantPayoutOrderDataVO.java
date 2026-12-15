package com.c2cpay.payout.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.BeanUtils;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.c2cpay.merchant.domain.Merchant;
import com.c2cpay.payout.domain.PayoutOrder;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class ExportLowerMerchantPayoutOrderDataVO {

	@ExcelProperty("订单号")
	private String orderNo;

	@ExcelProperty("商户单号")
	private String merchantOrderNo;

	@ExcelProperty("商户号")
	private String merchantUserName;

	@ExcelProperty("商户名")
	private String merchantName;

	@ExcelProperty("金额")
	private BigDecimal amount;

	@ExcelProperty("我的利润")
	private BigDecimal myAgentProfit;

	@ExcelProperty("下发时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<ExportLowerMerchantPayoutOrderDataVO> convertFor(List<PayoutOrder> pos,
			Map<String, BigDecimal> profitMap) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ExportLowerMerchantPayoutOrderDataVO> vos = new ArrayList<>();
		for (PayoutOrder po : pos) {
			ExportLowerMerchantPayoutOrderDataVO vo = new ExportLowerMerchantPayoutOrderDataVO();
			BeanUtils.copyProperties(po, vo);
			Merchant merchant = po.getMerchant();
			if (merchant != null) {
				vo.setMerchantUserName(merchant.getUserName());
				vo.setMerchantName(merchant.getMerchantName());
			}
			if (profitMap != null) {
				vo.setMyAgentProfit(profitMap.getOrDefault(po.getId(), BigDecimal.ZERO));
			}
			vos.add(vo);
		}
		return vos;
	}

}
