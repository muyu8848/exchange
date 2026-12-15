package com.aicompute.compute.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.aicompute.common.exception.BizException;
import com.aicompute.common.utils.AmountUtils;
import com.aicompute.common.utils.IdUtils;
import com.aicompute.common.vo.PageResult;
import com.aicompute.compute.domain.ComputeBillingConfig;
import com.aicompute.compute.domain.ComputeFavorite;
import com.aicompute.compute.domain.ComputeMachineModel;
import com.aicompute.compute.param.AddOrUpdateComputeMachineModelParam;
import com.aicompute.compute.param.ComputeMachineModelQueryCondParam;
import com.aicompute.compute.param.ComputeMarketQueryParam;
import com.aicompute.compute.param.PreviewMachineModelProfitParam;
import com.aicompute.compute.repo.ComputeFavoriteRepo;
import com.aicompute.compute.repo.ComputeMachineModelRepo;
import com.aicompute.compute.vo.ComputeMachineModelVO;
import com.aicompute.compute.vo.MachineModelProfitPreviewVO;
import com.aicompute.constants.Constant;

import cn.hutool.core.util.StrUtil;

@Validated
@Service
public class ComputeMachineModelService {

	/** 收益测算默认目标回本天数 */
	private static final int DEFAULT_TARGET_PAYBACK_DAYS = 365;

	@Autowired
	private ComputeMachineModelRepo computeMachineModelRepo;

	@Autowired
	private ComputeFavoriteRepo computeFavoriteRepo;

	@Autowired
	private ComputeBillingConfigService computeBillingConfigService;

	// ===== 客户端 =====

	/** 市场机型列表：默认按排序号，支持租金升降序；onlySaved 需登录 */
	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ComputeMachineModelVO> findEnabledModels(@Valid ComputeMarketQueryParam param) {
		List<String> savedModelIds = null;
		if (Boolean.TRUE.equals(param.getOnlySaved())) {
			if (StrUtil.isBlank(param.getMemberAccountId())) {
				return new ArrayList<>();
			}
			savedModelIds = computeFavoriteRepo
					.findByMemberAccountIdOrderByCreateTimeDesc(param.getMemberAccountId()).stream()
					.map(ComputeFavorite::getModelId).collect(Collectors.toList());
			if (savedModelIds.isEmpty()) {
				return new ArrayList<>();
			}
		}
		List<ComputeMachineModel> pos = computeMachineModelRepo.findAll(param.buildSpecification(savedModelIds),
				resolveMarketSort(param.getSort()));
		return ComputeMachineModelVO.convertFor(pos);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ComputeMachineModelVO getEnabledModelDetail(@NotBlank String id) {
		ComputeMachineModel po = computeMachineModelRepo.findByIdAndDeletedFlagFalse(id).orElse(null);
		if (po == null || !Constant.启用状态_启用.equals(po.getStatus())) {
			throw new BizException("机型不存在或已下架");
		}
		return ComputeMachineModelVO.convertFor(po);
	}

	// ===== 后台 =====

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ComputeMachineModelVO findById(@NotBlank String id) {
		return ComputeMachineModelVO.convertFor(requireById(id));
	}

	/**
	 * 收益测算：按「租金 − 电费 − 托管费」算日净收益与回本天数，并按目标回本天数反推建议出租价。
	 * <p>
	 * 只读测算，不修改机型与计费配置。
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public MachineModelProfitPreviewVO previewProfit(@Valid PreviewMachineModelProfitParam param) {
		ComputeMachineModel model = requireById(param.getModelId());
		ComputeBillingConfig config = computeBillingConfigService.getConfig();
		int usagePercent = param.getUsagePercent() == null ? config.getDefaultUsagePercent()
				: param.getUsagePercent();
		BigDecimal hourlyRate = StrUtil.isBlank(param.getHourlyRate()) ? model.getHourlyRate()
				: AmountUtils.parseYuan(param.getHourlyRate(), "出租单价");
		if (hourlyRate == null) {
			throw new BizException("机型未设置出租指导价");
		}

		BigDecimal hours = BigDecimal.valueOf(24L * usagePercent).divide(BigDecimal.valueOf(100),
				Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal rent = hourlyRate.multiply(hours).setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal powerKw = model.getPowerKw() == null ? BigDecimal.ZERO : model.getPowerKw();
		BigDecimal electricity = powerKw.multiply(hours).multiply(config.getElectricityPrice())
				.setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal dailyFee = (model.getDailyFee() == null ? BigDecimal.ZERO : model.getDailyFee())
				.setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal netAmount = rent.subtract(electricity).subtract(dailyFee)
				.setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal price = model.getPrice() == null ? BigDecimal.ZERO : model.getPrice();
		int targetPaybackDays = param.getTargetPaybackDays() == null ? DEFAULT_TARGET_PAYBACK_DAYS
				: param.getTargetPaybackDays();

		MachineModelProfitPreviewVO vo = new MachineModelProfitPreviewVO();
		vo.setModelId(model.getId());
		vo.setModelCode(model.getModelCode());
		vo.setName(model.getName());
		vo.setPrice(AmountUtils.toYuan(price));
		vo.setHourlyRate(AmountUtils.toYuan(hourlyRate));
		vo.setUsagePercent(usagePercent);
		vo.setHours(hours);
		vo.setRent(AmountUtils.toYuan(rent));
		vo.setElectricity(AmountUtils.toYuan(electricity));
		vo.setDailyFee(AmountUtils.toYuan(dailyFee));
		vo.setNetAmount(AmountUtils.toYuan(netAmount));
		vo.setTargetPaybackDays(targetPaybackDays);
		if (price.signum() > 0) {
			vo.setYieldRate(netAmount.multiply(BigDecimal.valueOf(365L)).multiply(BigDecimal.valueOf(100L))
					.divide(price, Constant.算力金额小数位数, RoundingMode.HALF_UP));
			if (netAmount.signum() > 0) {
				vo.setPaybackDays(price.divide(netAmount, 0, RoundingMode.CEILING).intValue());
			}
		}
		if (price.signum() > 0 && hours.signum() > 0) {
			BigDecimal targetNet = price.divide(BigDecimal.valueOf(targetPaybackDays), Constant.算力金额小数位数,
					RoundingMode.HALF_UP);
			BigDecimal suggested = targetNet.add(dailyFee).add(electricity).divide(hours,
					Constant.算力金额小数位数, RoundingMode.HALF_UP);
			vo.setSuggestedHourlyRate(AmountUtils.toYuan(suggested));
		}
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<ComputeMachineModelVO> findMachineModelByPage(@Valid ComputeMachineModelQueryCondParam param) {
		Page<ComputeMachineModel> result = computeMachineModelRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(),
						Sort.by(Sort.Order.asc("sortNum"), Sort.Order.asc("createTime"), Sort.Order.asc("id"))));
		return new PageResult<>(ComputeMachineModelVO.convertFor(result.getContent()), param.getPageNum(),
				param.getPageSize(), result.getTotalElements());
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void addOrUpdate(@Valid AddOrUpdateComputeMachineModelParam param) {
		validateType(param.getType());
		BigDecimal price = AmountUtils.parseYuan(param.getPrice(), "购机价");
		BigDecimal hourlyRate = AmountUtils.parseYuan(param.getHourlyRate(), "出租指导价");
		BigDecimal dailyFee = AmountUtils.parseYuan(param.getDailyFee(), "托管日费");
		if (price.compareTo(BigDecimal.ZERO) < 0) {
			throw new BizException("购机价不能小于0");
		}
		if (hourlyRate.compareTo(BigDecimal.ZERO) < 0) {
			throw new BizException("出租指导价不能小于0");
		}
		if (dailyFee.compareTo(BigDecimal.ZERO) < 0) {
			throw new BizException("托管日费不能小于0");
		}

		LocalDateTime now = LocalDateTime.now();
		ComputeMachineModel po;
		if (StrUtil.isBlank(param.getId())) {
			if (computeMachineModelRepo.existsByModelCodeAndDeletedFlagFalse(param.getModelCode())) {
				throw new BizException("机型编码已存在");
			}
			po = new ComputeMachineModel();
			po.setId(IdUtils.getId());
			po.setCreateTime(now);
			po.setDeletedFlag(false);
			// 新增机型默认下架，由后台在列表中确认配置后手动上架
			po.setStatus(Constant.启用状态_停用);
		} else {
			po = requireById(param.getId());
			if (computeMachineModelRepo.existsByModelCodeAndDeletedFlagFalseAndIdNot(param.getModelCode(),
					param.getId())) {
				throw new BizException("机型编码已存在");
			}
		}
		po.setModelCode(param.getModelCode().trim());
		po.setName(param.getName().trim());
		po.setGpu(param.getGpu().trim());
		po.setModelType(param.getType());
		po.setCardCount(param.getCardCount());
		po.setVramGb(param.getVramGb());
		po.setCpuCores(param.getCpuCores());
		po.setRamGb(param.getRamGb());
		po.setSsdTb(param.getSsdTb());
		po.setPrice(price);
		po.setHourlyRate(hourlyRate);
		po.setPowerKw(param.getPowerKw());
		po.setDailyFee(dailyFee);
		po.setUseCase(param.getUseCase().trim());
		po.setImageUrl(StrUtil.isBlank(param.getImageUrl()) ? null : param.getImageUrl().trim());
		po.setSortNum(param.getSortNum() == null ? 0 : param.getSortNum());
		// 上下架只走 updateStatus，新增/编辑不改动状态
		po.setUpdateTime(now);
		computeMachineModelRepo.save(po);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void delById(@NotBlank String id) {
		ComputeMachineModel po = requireById(id);
		po.deleted();
		computeMachineModelRepo.save(po);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void updateStatus(@NotBlank String id, @NotBlank String status) {
		if (!Constant.启用状态_启用.equals(status) && !Constant.启用状态_停用.equals(status)) {
			throw new BizException("状态值不合法");
		}
		ComputeMachineModel po = requireById(id);
		po.setStatus(status);
		po.setUpdateTime(LocalDateTime.now());
		computeMachineModelRepo.save(po);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void updateSortNum(@NotBlank String id, @NotNull Integer sortNum) {
		if (sortNum < 0) {
			throw new BizException("排序号不能小于0");
		}
		ComputeMachineModel po = requireById(id);
		po.setSortNum(sortNum);
		po.setUpdateTime(LocalDateTime.now());
		computeMachineModelRepo.save(po);
	}

	private ComputeMachineModel requireById(String id) {
		return computeMachineModelRepo.findByIdAndDeletedFlagFalse(id)
				.orElseThrow(() -> new BizException("机型不存在"));
	}

	private void validateType(String type) {
		if (!Constant.机型类型_推理.equals(type) && !Constant.机型类型_通算.equals(type)
				&& !Constant.机型类型_训练.equals(type)) {
			throw new BizException("机型定位不正确");
		}
	}

	private Sort resolveMarketSort(String sort) {
		if ("asc".equalsIgnoreCase(sort)) {
			return Sort.by(Sort.Order.asc("hourlyRate"), Sort.Order.asc("id"));
		}
		if ("desc".equalsIgnoreCase(sort)) {
			return Sort.by(Sort.Order.desc("hourlyRate"), Sort.Order.asc("id"));
		}
		return Sort.by(Sort.Order.asc("sortNum"), Sort.Order.asc("id"));
	}

}
