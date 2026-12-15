package com.aicompute.compute.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.aicompute.compute.domain.ComputeHostOrder;
import com.aicompute.constants.Constant;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

/**
 * 主机订单导出数据：金额按元输出，自有主机额外导出登记设备信息。
 */
@Data
public class ExportComputeHostOrderDataVO {

	@ExcelProperty("订单号")
	private String orderNo;

	@ExcelProperty("会员账号")
	private Long memberUid;

	@ExcelProperty("来源")
	private String sourceName;

	@ExcelProperty("状态")
	private String statusName;

	@ExcelProperty("购机价(元)")
	private BigDecimal price;

	@ExcelProperty("出租单价(元/小时)")
	private BigDecimal hourlyRate;

	@ExcelProperty("托管日费(元/天)")
	private BigDecimal dailyFee;

	@ExcelProperty("运行功率(kW)")
	private BigDecimal powerKw;

	@ExcelProperty("出租率(%)")
	private Integer usagePercent;

	@ExcelProperty("日结欠款(元)")
	private BigDecimal debtAmount;

	@ExcelProperty("自有设备")
	private String ownAlias;

	@ExcelProperty("退租时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime returnedTime;

	@ExcelProperty("退款金额(元)")
	private BigDecimal returnRefund;

	@ExcelProperty("创建时间")
	@DateTimeFormat("yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<ExportComputeHostOrderDataVO> convertFor(List<ComputeHostOrder> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ExportComputeHostOrderDataVO> vos = new ArrayList<>();
		for (ComputeHostOrder po : pos) {
			ExportComputeHostOrderDataVO vo = new ExportComputeHostOrderDataVO();
			BeanUtils.copyProperties(po, vo);
			vo.setSourceName(getSourceName(po.getSource()));
			vo.setStatusName(getStatusName(po.getStatus()));
			if (po.getMemberAccount() != null) {
				vo.setMemberUid(po.getMemberAccount().getUid());
			}
			vos.add(vo);
		}
		return vos;
	}

	/** 订单来源中文名；未知来源返回原值 */
	public static String getSourceName(String source) {
		if (Constant.主机订单来源_平台.equals(source)) {
			return "平台购机";
		}
		if (Constant.主机订单来源_自有.equals(source)) {
			return "自有主机";
		}
		return source;
	}

	/** 订单状态中文名；未知状态返回原值 */
	public static String getStatusName(String status) {
		if (Constant.主机订单状态_待出租.equals(status)) {
			return "待出租";
		}
		if (Constant.主机订单状态_出租中.equals(status)) {
			return "出租中";
		}
		if (Constant.主机订单状态_已暂停.equals(status)) {
			return "已暂停";
		}
		if (Constant.主机订单状态_已退租.equals(status)) {
			return "已退租";
		}
		return status;
	}

}
