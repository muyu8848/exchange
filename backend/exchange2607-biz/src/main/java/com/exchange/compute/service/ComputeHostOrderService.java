package com.aicompute.compute.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import com.aicompute.compute.domain.ComputeHostOrder;
import com.aicompute.compute.domain.ComputeHostingApplication;
import com.aicompute.compute.domain.ComputeMachineModel;
import com.aicompute.compute.param.ComputeHostOrderQueryCondParam;
import com.aicompute.compute.param.PurchaseHostOrderParam;
import com.aicompute.compute.repo.ComputeHostOrderRepo;
import com.aicompute.compute.repo.ComputeMachineModelRepo;
import com.aicompute.compute.vo.ComputeHostOrderVO;
import com.aicompute.compute.vo.ExportComputeHostOrderDataVO;
import com.aicompute.constants.Constant;
import com.aicompute.log.domain.MemberAssetChangeLog;
import com.aicompute.log.repo.MemberAssetChangeLogRepo;
import com.aicompute.member.service.MemberAssetBiz;

@Validated
@Service
public class ComputeHostOrderService {

	/** 出租单价上限（元/小时） */
	private static final BigDecimal MAX_HOURLY_RATE = new BigDecimal("999.00");

	private static final DateTimeFormatter ORDER_NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	@Autowired
	private ComputeHostOrderRepo computeHostOrderRepo;

	@Autowired
	private ComputeMachineModelRepo computeMachineModelRepo;

	@Autowired
	private ComputeBillingConfigService computeBillingConfigService;

	@Autowired
	private MemberAssetBiz memberAssetBiz;

	@Autowired
	private MemberAssetChangeLogRepo memberAssetChangeLogRepo;

	// ===== 购机 =====

	/**
	 * 平台购机：校验机型与费率 → 扣可用余额 → 按台建单（待出租）→ 写一条购机流水。
	 * 
	 * @return 新订单 id 列表
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public List<String> purchase(@Valid PurchaseHostOrderParam param) {
		ComputeMachineModel model = computeMachineModelRepo.findByIdAndDeletedFlagFalse(param.getModelId())
				.orElse(null);
		if (model == null || !Constant.启用状态_启用.equals(model.getStatus())) {
			throw new BizException("机型不存在或已下架");
		}

		BigDecimal hourlyRate = AmountUtils.parseYuan(param.getHourlyRate(), "出租单价");
		if (hourlyRate.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BizException("出租单价必须大于0");
		}
		if (hourlyRate.compareTo(MAX_HOURLY_RATE) > 0) {
			throw new BizException("出租单价不能超过" + AmountUtils.toYuan(MAX_HOURLY_RATE) + "元/小时");
		}

		BigDecimal totalAmount = model.getPrice().multiply(BigDecimal.valueOf(param.getQuantity()))
				.setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal balanceBefore = memberAssetBiz.reduceAvailable(param.getMemberAccountId(), totalAmount);

		ComputeBillingConfig config = computeBillingConfigService.getConfig();
		LocalDateTime now = LocalDateTime.now();
		List<ComputeHostOrder> orders = new ArrayList<>();
		for (int i = 0; i < param.getQuantity(); i++) {
			ComputeHostOrder order = new ComputeHostOrder();
			order.setId(IdUtils.getId());
			order.setOrderNo(buildOrderNo(order.getId()));
			order.setMemberAccountId(param.getMemberAccountId());
			order.setModelId(model.getId());
			order.setSource(Constant.主机订单来源_平台);
			order.setStatus(Constant.主机订单状态_待出租);
			order.setPrice(model.getPrice());
			order.setHourlyRate(hourlyRate);
			order.setDailyFee(model.getDailyFee());
			order.setPowerKw(model.getPowerKw());
			order.setUsagePercent(config.getDefaultUsagePercent());
			order.setDebtAmount(BigDecimal.ZERO);
			order.setCreateTime(now);
			order.setUpdateTime(now);
			order.setDeletedFlag(false);
			orders.add(order);
		}
		computeHostOrderRepo.saveAll(orders);

		memberAssetChangeLogRepo.save(MemberAssetChangeLog.buildWithHostPurchase(param.getMemberAccountId(),
				balanceBefore, totalAmount, orders.get(0).getOrderNo()));

		return orders.stream().map(ComputeHostOrder::getId).collect(Collectors.toList());
	}

	/** 自有主机托管通过：登记一台自有主机订单（由申请推进调用，复用调用方事务） */
	public void createSelfHostOrder(ComputeHostingApplication application) {
		if (computeHostOrderRepo.findByApplicationIdAndDeletedFlagFalse(application.getId()) != null) {
			return;
		}
		LocalDateTime now = LocalDateTime.now();
		ComputeHostOrder order = new ComputeHostOrder();
		order.setId(IdUtils.getId());
		order.setOrderNo(buildOrderNo(order.getId()));
		order.setMemberAccountId(application.getMemberAccountId());
		order.setModelId(application.getModelId());
		order.setSource(Constant.主机订单来源_自有);
		order.setStatus(Constant.主机订单状态_待出租);
		order.setPrice(application.getCost());
		order.setHourlyRate(application.getHourlyRate());
		order.setDailyFee(application.getDailyFee());
		order.setPowerKw(application.getPowerKw());
		order.setUsagePercent(application.getUsagePercent());
		order.setOwnAlias(application.getAlias());
		order.setOwnGpu(application.getGpu());
		order.setOwnCardCount(application.getCardCount());
		order.setOwnVramGb(application.getVramGb());
		order.setOwnPowerKw(application.getPowerKw());
		order.setOwnDailyFee(application.getDailyFee());
		order.setApplicationId(application.getId());
		order.setDebtAmount(BigDecimal.ZERO);
		order.setCreateTime(now);
		order.setUpdateTime(now);
		order.setDeletedFlag(false);
		computeHostOrderRepo.save(order);
	}

	// ===== 客户端：我的主机 =====

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ComputeHostOrderVO> findMyOrders(@NotBlank String memberAccountId) {
		return ComputeHostOrderVO.convertFor(
				computeHostOrderRepo.findByMemberAccountIdAndDeletedFlagFalseOrderByCreateTimeDesc(memberAccountId));
	}

	// ===== 后台：订单对账 =====

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<ComputeHostOrderVO> findHostOrderByPage(@Valid ComputeHostOrderQueryCondParam param) {
		Page<ComputeHostOrder> result = computeHostOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(),
						Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id"))));
		List<ComputeHostOrderVO> vos = ComputeHostOrderVO.convertFor(result.getContent());
		fillModelNames(vos);
		return new PageResult<>(vos, param.getPageNum(), param.getPageSize(), result.getTotalElements());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ComputeHostOrderVO findHostOrderById(@NotBlank String id) {
		ComputeHostOrder order = computeHostOrderRepo.findById(id).orElse(null);
		if (order == null) {
			throw new BizException("主机订单不存在");
		}
		ComputeHostOrderVO vo = ComputeHostOrderVO.convertFor(order);
		fillModelNames(Collections.singletonList(vo));
		return vo;
	}

	/** 回填机型名称（列表不展示，详情用） */
	private void fillModelNames(List<ComputeHostOrderVO> vos) {
		if (vos == null || vos.isEmpty()) {
			return;
		}
		List<String> modelIds = vos.stream().map(ComputeHostOrderVO::getModelId)
				.filter(id -> id != null && !id.isEmpty()).distinct().collect(Collectors.toList());
		if (modelIds.isEmpty()) {
			return;
		}
		Map<String, String> nameMap = new HashMap<>();
		computeMachineModelRepo.findAllById(modelIds).forEach(model -> nameMap.put(model.getId(), model.getName()));
		vos.forEach(vo -> vo.setModelName(nameMap.get(vo.getModelId())));
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ExportComputeHostOrderDataVO> findExportData(ComputeHostOrderQueryCondParam param) {
		return ExportComputeHostOrderDataVO.convertFor(computeHostOrderRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id"))));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void updateRate(@NotBlank String memberAccountId, @NotBlank String orderId, @NotBlank String hourlyRate) {
		ComputeHostOrder order = requireOwnedOrder(memberAccountId, orderId);
		if (Constant.主机订单状态_已退租.equals(order.getStatus())) {
			throw new BizException("主机已退租");
		}
		BigDecimal rate = AmountUtils.parseYuan(hourlyRate, "出租单价");
		if (rate.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BizException("出租单价必须大于0");
		}
		if (rate.compareTo(MAX_HOURLY_RATE) > 0) {
			throw new BizException("出租单价不能超过" + AmountUtils.toYuan(MAX_HOURLY_RATE) + "元/小时");
		}
		order.setHourlyRate(rate);
		order.setUpdateTime(LocalDateTime.now());
		computeHostOrderRepo.save(order);
	}

	/** 开启/暂停出租 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void updateRenting(@NotBlank String memberAccountId, @NotBlank String orderId, @NotNull Boolean renting) {
		ComputeHostOrder order = requireOwnedOrder(memberAccountId, orderId);
		if (Constant.主机订单状态_已退租.equals(order.getStatus())) {
			throw new BizException("主机已退租");
		}
		order.setStatus(renting ? Constant.主机订单状态_出租中 : Constant.主机订单状态_已暂停);
		order.setUpdateTime(LocalDateTime.now());
		computeHostOrderRepo.save(order);
	}

	/**
	 * 退租：仅平台购机订单可按计费配置的退款比例退现金（先抵扣日结欠款），自有主机需通过托管申请退托； 退租后不再参与日结。
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void returnOrder(@NotBlank String memberAccountId, @NotBlank String orderId) {
		ComputeHostOrder order = requireOwnedOrder(memberAccountId, orderId);
		if (Constant.主机订单状态_已退租.equals(order.getStatus())) {
			return;
		}
		if (Constant.主机订单来源_自有.equals(order.getSource())) {
			throw new BizException("自有主机请通过托管申请提交退托");
		}
		ComputeBillingConfig config = computeBillingConfigService.getConfig();
		BigDecimal gross = order.getPrice().multiply(BigDecimal.valueOf(config.getReturnRefundPercent()))
				.divide(BigDecimal.valueOf(100), Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal debt = order.getDebtAmount() == null ? BigDecimal.ZERO : order.getDebtAmount();
		BigDecimal offset = gross.min(debt);
		order.setDebtAmount(debt.subtract(offset));
		BigDecimal refund = gross.subtract(offset);
		if (refund.compareTo(BigDecimal.ZERO) > 0) {
			BigDecimal balanceBefore = memberAssetBiz.addAvailable(order.getMemberAccountId(), refund);
			memberAssetChangeLogRepo.save(MemberAssetChangeLog.buildWithHostRefund(order.getMemberAccountId(),
					balanceBefore, refund, order.getOrderNo()));
		}
		LocalDateTime now = LocalDateTime.now();
		order.setStatus(Constant.主机订单状态_已退租);
		order.setReturnedTime(now);
		order.setReturnRefund(refund);
		order.setUpdateTime(now);
		computeHostOrderRepo.save(order);
	}

	/** 退托申请时同步退掉对应的自有主机订单（自有主机无现金退款） */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void returnSelfHostByApplication(String applicationId) {
		ComputeHostOrder order = computeHostOrderRepo.findByApplicationIdAndDeletedFlagFalse(applicationId);
		if (order == null || Constant.主机订单状态_已退租.equals(order.getStatus())) {
			return;
		}
		LocalDateTime now = LocalDateTime.now();
		order.setStatus(Constant.主机订单状态_已退租);
		order.setReturnedTime(now);
		order.setReturnRefund(BigDecimal.ZERO);
		order.setUpdateTime(now);
		computeHostOrderRepo.save(order);
	}

	private ComputeHostOrder requireOwnedOrder(String memberAccountId, String orderId) {
		ComputeHostOrder order = computeHostOrderRepo.findById(orderId).orElse(null);
		if (order == null || Boolean.TRUE.equals(order.getDeletedFlag())
				|| !memberAccountId.equals(order.getMemberAccountId())) {
			throw new BizException("主机订单不存在");
		}
		return order;
	}

	private String buildOrderNo(String id) {
		return "HO" + LocalDateTime.now().format(ORDER_NO_TIME_FORMATTER) + id.substring(id.length() - 6);
	}

}
