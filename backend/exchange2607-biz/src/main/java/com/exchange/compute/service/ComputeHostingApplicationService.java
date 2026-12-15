package com.aicompute.compute.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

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
import com.aicompute.compute.domain.ComputeHostingApplication;
import com.aicompute.compute.domain.ComputeHostingApplicationLog;
import com.aicompute.compute.domain.ComputeMachineModel;
import com.aicompute.compute.param.AuditHostingApplicationParam;
import com.aicompute.compute.param.CancelHostingApplicationParam;
import com.aicompute.compute.param.ConfirmHostingReturnParam;
import com.aicompute.compute.param.CreateHostingApplicationParam;
import com.aicompute.compute.param.HostingApplicationQueryCondParam;
import com.aicompute.compute.repo.ComputeHostingApplicationLogRepo;
import com.aicompute.compute.repo.ComputeHostingApplicationRepo;
import com.aicompute.compute.repo.ComputeMachineModelRepo;
import com.aicompute.compute.vo.ComputeHostingApplicationLogVO;
import com.aicompute.compute.vo.ComputeHostingApplicationVO;
import com.aicompute.constants.Constant;
import com.aicompute.notification.service.MemberNotificationBiz;

import cn.hutool.core.util.StrUtil;

/**
 * 自有主机托管申请：提交 → 后台审核 → 交接 → 上架 → 已托管（自动生成自有主机订单）。
 * <p>
 * 未托管可直接撤回；已托管先提交退托申请，后台确认后才退托并退掉对应自有主机订单。
 */
@Validated
@Service
public class ComputeHostingApplicationService {

	/** 推进顺序 */
	private static final List<String> STAGES = Arrays.asList(Constant.托管申请阶段_审核中,
			Constant.托管申请阶段_交接中, Constant.托管申请阶段_上架中, Constant.托管申请阶段_已托管);

	/** 结束态：撤回 / 驳回 / 退托 */
	private static final List<String> CLOSED_STAGES = Collections.unmodifiableList(Arrays.asList(
			Constant.托管申请阶段_已撤回, Constant.托管申请阶段_已驳回, Constant.托管申请阶段_已退托));

	@Autowired
	private ComputeHostingApplicationRepo computeHostingApplicationRepo;

	@Autowired
	private ComputeHostingApplicationLogRepo computeHostingApplicationLogRepo;

	@Autowired
	private ComputeMachineModelRepo computeMachineModelRepo;

	@Autowired
	private ComputeBillingConfigService computeBillingConfigService;

	@Autowired
	private ComputeHostOrderService computeHostOrderService;

	@Autowired
	private MemberNotificationBiz memberNotificationBiz;

	// ===== 客户端 =====

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public String create(@Valid CreateHostingApplicationParam param) {
		ComputeMachineModel model = computeMachineModelRepo.findByIdAndDeletedFlagFalse(param.getModelId())
				.orElse(null);
		if (model == null) {
			throw new BizException("参考机型不存在");
		}
		validateRegion(param.getRegion());

		String alias = param.getAlias().trim();
		String gpu = param.getGpu().trim();
		if (computeHostingApplicationRepo.existsByMemberAccountIdAndAliasIgnoreCaseAndStageNotIn(
				param.getMemberAccountId(), alias, CLOSED_STAGES)) {
			throw new BizException("设备名称已存在");
		}

		BigDecimal hourlyRate = AmountUtils.parseYuan(param.getHourlyRate(), "出租单价");
		if (hourlyRate.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BizException("出租单价必须大于0");
		}
		if (hourlyRate.compareTo(new BigDecimal("999.00")) > 0) {
			throw new BizException("出租单价不能超过999.00元/小时");
		}
		BigDecimal cost = BigDecimal.ZERO;
		if (StrUtil.isNotBlank(param.getCost())) {
			cost = AmountUtils.parseYuan(param.getCost(), "购机成本");
			if (cost.compareTo(BigDecimal.ZERO) < 0) {
				throw new BizException("购机成本不能小于0");
			}
		}

		ComputeBillingConfig config = computeBillingConfigService.getConfig();
		BigDecimal dailyFee = config.getHostingBaseFee()
				.add(config.getHostingCardFee().multiply(BigDecimal.valueOf(param.getCardCount())))
				.setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);

		LocalDateTime now = LocalDateTime.now();
		ComputeHostingApplication po = new ComputeHostingApplication();
		po.setId(IdUtils.getId());
		po.setRefNo(buildRefNo(param.getMemberAccountId()));
		po.setMemberAccountId(param.getMemberAccountId());
		po.setModelId(model.getId());
		po.setAlias(alias);
		po.setGpu(gpu);
		po.setCardCount(param.getCardCount());
		po.setVramGb(param.getVramGb());
		po.setCpuCores(param.getCpuCores());
		po.setRamGb(param.getRamGb());
		po.setSsdTb(param.getSsdTb());
		po.setPowerKw(param.getPowerKw());
		po.setDailyFee(dailyFee);
		po.setHourlyRate(hourlyRate);
		po.setUsagePercent(param.getUsagePercent());
		po.setCost(cost);
		po.setRegion(param.getRegion());
		po.setStage(Constant.托管申请阶段_审核中);
		po.setCreateTime(now);
		po.setUpdateTime(now);
		computeHostingApplicationRepo.save(po);

		saveLog(po, null, po.getStage(), Constant.托管申请操作方_会员, "提交托管申请");
		return po.getId();
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ComputeHostingApplicationVO> findMyApplications(@NotBlank String memberAccountId) {
		return ComputeHostingApplicationVO
				.convertFor(computeHostingApplicationRepo.findByMemberAccountIdOrderByCreateTimeDesc(memberAccountId));
	}

	/** 申请详情：含流转时间线 */
	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ComputeHostingApplicationVO findMyDetail(@NotBlank String memberAccountId, @NotBlank String id) {
		ComputeHostingApplication po = computeHostingApplicationRepo.findById(id).orElse(null);
		if (po == null || !memberAccountId.equals(po.getMemberAccountId())) {
			throw new BizException("申请不存在");
		}
		return buildDetail(po);
	}

	/** 撤回申请（未托管）或提交退托申请（已托管，保持已托管并等待后台确认） */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void cancelApplication(@Valid CancelHostingApplicationParam param) {
		ComputeHostingApplication po = computeHostingApplicationRepo.findById(param.getId()).orElse(null);
		if (po == null || !param.getMemberAccountId().equals(po.getMemberAccountId())) {
			throw new BizException("申请不存在");
		}
		if (CLOSED_STAGES.contains(po.getStage())) {
			return;
		}
		LocalDateTime now = LocalDateTime.now();
		String remark = StrUtil.isBlank(param.getReason()) ? "" : param.getReason().trim();
		if (Constant.托管申请阶段_已托管.equals(po.getStage())) {
			if (po.getReturnApplyTime() != null) {
				throw new BizException("退托申请已提交，请等待后台处理");
			}
			po.setReturnApplyTime(now);
			po.setReturnReason(remark);
			po.setUpdateTime(now);
			computeHostingApplicationRepo.save(po);
			saveLog(po, po.getStage(), po.getStage(), Constant.托管申请操作方_会员,
					StrUtil.isBlank(remark) ? "申请退托" : "申请退托：" + remark);
			return;
		}
		String fromStage = po.getStage();
		po.setStage(Constant.托管申请阶段_已撤回);
		po.setClosedTime(now);
		po.setUpdateTime(now);
		computeHostingApplicationRepo.save(po);
		saveLog(po, fromStage, po.getStage(), Constant.托管申请操作方_会员,
				StrUtil.isBlank(remark) ? "撤回申请" : "撤回申请：" + remark);
	}

	// ===== 后台 =====

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<ComputeHostingApplicationVO> findByPage(@Valid HostingApplicationQueryCondParam param) {
		Page<ComputeHostingApplication> result = computeHostingApplicationRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(),
						Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id"))));
		return new PageResult<>(ComputeHostingApplicationVO.convertFor(result.getContent()), param.getPageNum(),
				param.getPageSize(), result.getTotalElements());
	}

	/** 申请详情：含流转时间线 */
	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ComputeHostingApplicationVO findById(@NotBlank String id) {
		return buildDetail(requireById(id));
	}

	/** 审核通过：待审核 → 交接中 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ComputeHostingApplicationVO approve(@Valid AuditHostingApplicationParam param) {
		ComputeHostingApplication po = requireById(param.getId());
		if (!Constant.托管申请阶段_审核中.equals(po.getStage())) {
			throw new BizException("申请状态异常");
		}
		String remark = StrUtil.isBlank(param.getRemark()) ? "" : param.getRemark().trim();
		LocalDateTime now = LocalDateTime.now();
		String fromStage = po.getStage();
		po.setStage(Constant.托管申请阶段_交接中);
		po.setAuditRemark(remark);
		po.setAuditTime(now);
		po.setUpdateTime(now);
		computeHostingApplicationRepo.save(po);
		saveLog(po, fromStage, po.getStage(), Constant.托管申请操作方_后台,
				StrUtil.isBlank(remark) ? "审核通过" : "审核通过：" + remark);
		return ComputeHostingApplicationVO.convertFor(po);
	}

	/** 审核驳回：待审核 → 已驳回，并站内信通知会员 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ComputeHostingApplicationVO reject(@Valid AuditHostingApplicationParam param) {
		ComputeHostingApplication po = requireById(param.getId());
		if (!Constant.托管申请阶段_审核中.equals(po.getStage())) {
			throw new BizException("申请状态异常");
		}
		String remark = StrUtil.isBlank(param.getRemark()) ? "" : param.getRemark().trim();
		LocalDateTime now = LocalDateTime.now();
		String fromStage = po.getStage();
		po.setStage(Constant.托管申请阶段_已驳回);
		po.setAuditRemark(remark);
		po.setAuditTime(now);
		po.setClosedTime(now);
		po.setUpdateTime(now);
		computeHostingApplicationRepo.save(po);
		saveLog(po, fromStage, po.getStage(), Constant.托管申请操作方_后台,
				StrUtil.isBlank(remark) ? "审核驳回" : "审核驳回：" + remark);
		memberNotificationBiz.sendSystemMessage(po.getMemberAccountId(), "托管申请未通过",
				"您的托管申请「" + po.getAlias() + "」未通过审核" + (StrUtil.isBlank(remark) ? "" : "：" + remark));
		return ComputeHostingApplicationVO.convertFor(po);
	}

	/** 推进到下一阶段；进入「已托管」时自动登记自有主机订单（重复推进不会重复建单） */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ComputeHostingApplicationVO advance(@NotBlank String id) {
		ComputeHostingApplication po = requireById(id);
		int index = STAGES.indexOf(po.getStage());
		if (index < 0 || index >= STAGES.size() - 1) {
			return ComputeHostingApplicationVO.convertFor(po);
		}
		String fromStage = po.getStage();
		String nextStage = STAGES.get(index + 1);
		po.setStage(nextStage);
		po.setUpdateTime(LocalDateTime.now());
		computeHostingApplicationRepo.save(po);
		saveLog(po, fromStage, nextStage, Constant.托管申请操作方_后台,
				"推进至" + ComputeHostingApplicationLogVO.getStageName(nextStage));
		if (Constant.托管申请阶段_已托管.equals(nextStage)) {
			computeHostOrderService.createSelfHostOrder(po);
		}
		return ComputeHostingApplicationVO.convertFor(po);
	}

	/** 退托审核：同意→已退托并退掉自有主机订单；驳回→保持已托管并清空退托申请标记 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ComputeHostingApplicationVO confirmReturn(@Valid ConfirmHostingReturnParam param) {
		ComputeHostingApplication po = requireById(param.getId());
		if (!Constant.托管申请阶段_已托管.equals(po.getStage())) {
			throw new BizException("申请未托管，无法退托");
		}
		if (po.getReturnApplyTime() == null) {
			throw new BizException("会员未提交退托申请");
		}
		String remark = StrUtil.isBlank(param.getRemark()) ? "" : param.getRemark().trim();
		LocalDateTime now = LocalDateTime.now();
		po.setReturnAuditRemark(remark);
		po.setReturnAuditTime(now);
		po.setUpdateTime(now);
		if (Boolean.TRUE.equals(param.getApproved())) {
			po.setStage(Constant.托管申请阶段_已退托);
			po.setClosedTime(now);
			computeHostingApplicationRepo.save(po);
			computeHostOrderService.returnSelfHostByApplication(po.getId());
			saveLog(po, Constant.托管申请阶段_已托管, po.getStage(), Constant.托管申请操作方_后台,
					StrUtil.isBlank(remark) ? "退托审核通过" : "退托审核通过：" + remark);
			memberNotificationBiz.sendSystemMessage(po.getMemberAccountId(), "退托审核通过",
					"您的托管申请「" + po.getAlias() + "」已完成退托，主机已下架"
							+ (StrUtil.isBlank(remark) ? "" : "：" + remark));
			return ComputeHostingApplicationVO.convertFor(po);
		}
		po.setReturnApplyTime(null);
		po.setReturnReason(null);
		computeHostingApplicationRepo.save(po);
		saveLog(po, Constant.托管申请阶段_已托管, po.getStage(), Constant.托管申请操作方_后台,
				StrUtil.isBlank(remark) ? "退托申请驳回" : "退托申请驳回：" + remark);
		memberNotificationBiz.sendSystemMessage(po.getMemberAccountId(), "退托申请未通过",
				"您的托管申请「" + po.getAlias() + "」退托申请未通过，主机继续托管"
						+ (StrUtil.isBlank(remark) ? "" : "：" + remark));
		return ComputeHostingApplicationVO.convertFor(po);
	}

	/** 强制退托：无需会员申请，直接从已托管退托并退掉自有主机订单 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ComputeHostingApplicationVO forceReturn(@Valid AuditHostingApplicationParam param) {
		ComputeHostingApplication po = requireById(param.getId());
		if (!Constant.托管申请阶段_已托管.equals(po.getStage())) {
			throw new BizException("申请未托管，无法退托");
		}
		String remark = StrUtil.isBlank(param.getRemark()) ? "" : param.getRemark().trim();
		LocalDateTime now = LocalDateTime.now();
		po.setStage(Constant.托管申请阶段_已退托);
		po.setReturnAuditRemark(remark);
		po.setReturnAuditTime(now);
		po.setClosedTime(now);
		po.setUpdateTime(now);
		computeHostingApplicationRepo.save(po);
		computeHostOrderService.returnSelfHostByApplication(po.getId());
		saveLog(po, Constant.托管申请阶段_已托管, po.getStage(), Constant.托管申请操作方_后台,
				StrUtil.isBlank(remark) ? "后台强制退托" : "后台强制退托：" + remark);
		memberNotificationBiz.sendSystemMessage(po.getMemberAccountId(), "托管已终止",
				"您的托管申请「" + po.getAlias() + "」已被平台终止托管"
						+ (StrUtil.isBlank(remark) ? "" : "：" + remark));
		return ComputeHostingApplicationVO.convertFor(po);
	}

	private ComputeHostingApplicationVO buildDetail(ComputeHostingApplication po) {
		ComputeHostingApplicationVO vo = ComputeHostingApplicationVO.convertFor(po);
		vo.setLogs(ComputeHostingApplicationLogVO
				.convertFor(computeHostingApplicationLogRepo.findByApplicationIdOrderByCreateTimeAsc(po.getId())));
		return vo;
	}

	private void saveLog(ComputeHostingApplication po, String fromStage, String toStage, String operatorType,
			String remark) {
		ComputeHostingApplicationLog log = new ComputeHostingApplicationLog();
		log.setId(IdUtils.getId());
		log.setApplicationId(po.getId());
		log.setFromStage(fromStage);
		log.setToStage(toStage);
		log.setOperatorType(operatorType);
		log.setRemark(remark);
		log.setCreateTime(LocalDateTime.now());
		computeHostingApplicationLogRepo.save(log);
	}

	private ComputeHostingApplication requireById(String id) {
		return computeHostingApplicationRepo.findById(id).orElseThrow(() -> new BizException("申请不存在"));
	}

	private String buildRefNo(String memberAccountId) {
		long seq = computeHostingApplicationRepo.countByMemberAccountId(memberAccountId) + 1;
		return "TG-" + String.format("%04d", seq);
	}

	private void validateRegion(String region) {
		if (!Constant.托管区域_华东.equals(region) && !Constant.托管区域_华南.equals(region)
				&& !Constant.托管区域_西南.equals(region)) {
			throw new BizException("托管区域不正确");
		}
	}

}
