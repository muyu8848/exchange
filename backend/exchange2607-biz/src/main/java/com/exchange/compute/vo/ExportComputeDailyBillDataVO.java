package com.aicompute.compute.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.aicompute.compute.domain.ComputeDailyBill;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

/**
 * 日结账单导出数据：金额按元输出，便于与对账汇总核对。
 */
@Data
public class ExportComputeDailyBillDataVO {

	@ExcelProperty("账单日期")
	@DateTimeFormat("yyyy-MM-dd")
	private LocalDate billDay;

	@ExcelProperty("会员账号")
	private Long memberUid;

	@ExcelProperty("订单号")
	private String orderNo;

	@ExcelProperty("出租时长(小时)")
	private BigDecimal hours;

	@ExcelProperty("出租单价(元/小时)")
	private BigDecimal hourlyRate;

	@ExcelProperty("租金(元)")
	private BigDecimal rent;

	@ExcelProperty("电费(元)")
	private BigDecimal electricity;

	@ExcelProperty("托管费(元)")
	private BigDecimal fee;

	@ExcelProperty("净收益(元)")
	private BigDecimal netAmount;

	@ExcelProperty("余额变动(元)")
	private BigDecimal balanceChange;

	@ExcelProperty("欠款变动(元)")
	private BigDecimal debtChange;

	@ExcelProperty("记账时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<ExportComputeDailyBillDataVO> convertFor(List<ComputeDailyBill> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ExportComputeDailyBillDataVO> vos = new ArrayList<>();
		for (ComputeDailyBill po : pos) {
			ExportComputeDailyBillDataVO vo = new ExportComputeDailyBillDataVO();
			BeanUtils.copyProperties(po, vo);
			if (po.getMemberAccount() != null) {
				vo.setMemberUid(po.getMemberAccount().getUid());
			}
			vos.add(vo);
		}
		return vos;
	}

}
