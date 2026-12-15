package com.c2cpay.membertransfer.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.c2cpay.membertransfer.domain.MemberTransferOrder;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

@Data
public class ExportMemberTransferOrderDataVO {

	@ExcelProperty("订单号")
	private String orderNo;

	@ExcelProperty("转账金额")
	private BigDecimal amount;

	@ExcelProperty("手续费")
	private BigDecimal fee;

	@ExcelProperty("备注")
	private String remark;

	@ExcelProperty("转出会员账号")
	private String fromMemberUserName;

	@ExcelProperty("转出钱包地址")
	private String fromMemberWalletAddr;

	@ExcelProperty("转入会员账号")
	private String toMemberUserName;

	@ExcelProperty("转入钱包地址")
	private String toMemberWalletAddr;

	@ExcelProperty("提交时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<ExportMemberTransferOrderDataVO> convertFor(List<MemberTransferOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ExportMemberTransferOrderDataVO> vos = new ArrayList<>();
		for (MemberTransferOrder po : pos) {
			ExportMemberTransferOrderDataVO vo = new ExportMemberTransferOrderDataVO();
			BeanUtils.copyProperties(po, vo);
			if (po.getFromMember() != null) {
				vo.setFromMemberUserName(po.getFromMember().getUserName());
				vo.setFromMemberWalletAddr(po.getFromMember().getWalletAddr());
			}
			if (po.getToMember() != null) {
				vo.setToMemberUserName(po.getToMember().getUserName());
				vo.setToMemberWalletAddr(po.getToMember().getWalletAddr());
			}
			vos.add(vo);
		}
		return vos;
	}

}
