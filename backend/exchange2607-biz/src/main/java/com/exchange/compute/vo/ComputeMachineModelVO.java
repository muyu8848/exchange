package com.aicompute.compute.vo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;

import com.aicompute.common.utils.AmountUtils;
import com.aicompute.compute.domain.ComputeMachineModel;
import com.aicompute.dictconfig.DictHolder;
import com.fasterxml.jackson.annotation.JsonFormat;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;

/**
 * 机型视图：金额字段为「元」字符串，前端统一换算成「分」。
 */
@Data
public class ComputeMachineModelVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String id;

	/** 机型编码 */
	private String modelCode;

	private String name;

	private String gpu;

	/** 机型定位：inference / versatile / training */
	private String type;

	private Integer cardCount;

	private Integer vramGb;

	private Integer cpuCores;

	private Integer ramGb;

	private BigDecimal ssdTb;

	/** 购机价（元/台） */
	private String price;

	/** 出租指导价（元/小时） */
	private String hourlyRate;

	/** 整机运行功率（kW） */
	private BigDecimal powerKw;

	/** 托管日费（元/天） */
	private String dailyFee;

	private String useCase;

	/** 机型主图地址，为空时客户端用内置示意图兜底 */
	private String imageUrl;

	/** 上架状态：1-上架 0-下架（客户端返回恒为 1） */
	private String status;

	/** 上架状态名称，取 enableStatus 字典 */
	private String statusName;

	private Integer sortNum;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createTime;

	public static List<ComputeMachineModelVO> convertFor(List<ComputeMachineModel> pos) {
		if (CollectionUtil.isEmpty(pos)) {
			return new ArrayList<>();
		}
		List<ComputeMachineModelVO> vos = new ArrayList<>();
		for (ComputeMachineModel po : pos) {
			vos.add(convertFor(po));
		}
		return vos;
	}

	public static ComputeMachineModelVO convertFor(ComputeMachineModel po) {
		if (po == null) {
			return null;
		}
		ComputeMachineModelVO vo = new ComputeMachineModelVO();
		BeanUtils.copyProperties(po, vo);
		vo.setType(po.getModelType());
		vo.setPrice(AmountUtils.toYuan(po.getPrice()));
		vo.setHourlyRate(AmountUtils.toYuan(po.getHourlyRate()));
		vo.setDailyFee(AmountUtils.toYuan(po.getDailyFee()));
		vo.setStatusName(DictHolder.getDictItemName("machineModelStatus", po.getStatus()));
		return vo;
	}

}
