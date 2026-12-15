package com.aicompute.compute.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import com.aicompute.compute.domain.ComputeDailyBill;
import com.aicompute.compute.domain.ComputeHostOrder;
import com.aicompute.compute.param.ComputeDailyBillQueryCondParam;
import com.aicompute.compute.repo.ComputeDailyBillRepo;
import com.aicompute.compute.repo.ComputeHostOrderRepo;
import com.aicompute.compute.vo.ComputeDailyBillSubtotalVO;
import com.aicompute.compute.vo.ComputeDailyBillVO;
import com.aicompute.compute.vo.ExportComputeDailyBillDataVO;
import com.aicompute.compute.vo.SettleDailyBillResultVO;
import com.aicompute.constants.Constant;
import com.aicompute.log.domain.MemberAssetChangeLog;
import com.aicompute.log.repo.MemberAssetChangeLogRepo;
import com.aicompute.member.repo.MemberAccountRepo;
import com.aicompute.member.service.MemberAssetBiz;

import com.zengtengpeng.annotation.Lock;

/**
 * 主机日结：按「租金 − 电费 − 托管费」生成每日账单，并把净收益落到会员余额。
 * <p>
 * 净收益为负时扣到余额为 0 为止，差额记入订单欠款；后续正收益优先抵扣欠款再入账。
 */
@Validated
@Service
public class ComputeDailyBillService {

	@Autowired
	private ComputeDailyBillRepo computeDailyBillRepo;

	@Autowired
	private ComputeHostOrderRepo computeHostOrderRepo;

	@Autowired
	private ComputeBillingConfigService computeBillingConfigService;

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Autowired
	private MemberAssetBiz memberAssetBiz;

	@Autowired
	private MemberAssetChangeLogRepo memberAssetChangeLogRepo;

	/**
	 * 结算指定日期（供定时任务与后台补跑调用）：已退租主机跳过，同日同主机只记一次账。
	 */
	@Lock(keys = "'computeDailySettle'")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public SettleDailyBillResultVO settleDay(LocalDate day) {
		if (day == null) {
			throw new BizException("结算日期不能为空");
		}
		if (!day.isBefore(LocalDate.now())) {
			throw new BizException("只能结算今天之前的日期");
		}

		ComputeBillingConfig config = computeBillingConfigService.getConfig();
		List<ComputeHostOrder> orders = computeHostOrderRepo.findByStatusNotAndDeletedFlagFalse(Constant.主机订单状态_已退租);
		LocalDateTime now = LocalDateTime.now();
		BigDecimal creditTotal = BigDecimal.ZERO;
		BigDecimal deductTotal = BigDecimal.ZERO;
		int billCount = 0;

		for (ComputeHostOrder order : orders) {
			if (order.getCreateTime() != null && order.getCreateTime().toLocalDate().isAfter(day)) {
				continue;
			}
			if (computeDailyBillRepo.existsByOrderIdAndBillDay(order.getId(), day)) {
				continue;
			}
			ComputeDailyBill bill = buildBill(order, day, config, now);
			settleToBalance(bill, order);
			computeDailyBillRepo.save(bill);
			computeHostOrderRepo.save(order);
			billCount++;
			if (bill.getBalanceChange().signum() > 0) {
				creditTotal = creditTotal.add(bill.getBalanceChange());
			} else {
				deductTotal = deductTotal.add(bill.getBalanceChange().negate());
			}
		}

		SettleDailyBillResultVO vo = new SettleDailyBillResultVO();
		vo.setDay(day.toString());
		vo.setBillCount(billCount);
		vo.setCreditAmount(AmountUtils.toYuan(creditTotal));
		vo.setDeductAmount(AmountUtils.toYuan(deductTotal));
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ComputeDailyBillVO> findMyBills(@NotBlank String memberAccountId) {
		return ComputeDailyBillVO.convertFor(
				computeDailyBillRepo.findByMemberAccountIdOrderByBillDayDescCreateTimeDesc(memberAccountId));
	}

	// ===== 后台：对账 =====

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<ComputeDailyBillVO> findByPage(@Valid ComputeDailyBillQueryCondParam param) {
		Page<ComputeDailyBill> result = computeDailyBillRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(),
						Sort.by(Sort.Order.desc("billDay"), Sort.Order.desc("createTime"))));
		return new PageResult<>(ComputeDailyBillVO.convertFor(result.getContent()), param.getPageNum(),
				param.getPageSize(), result.getTotalElements());
	}

	/** 对账汇总：按查询条件合计租金、电费、托管费、净收益与余额/欠款变动 */
	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ComputeDailyBillSubtotalVO subtotal(ComputeDailyBillQueryCondParam param) {
		List<ComputeDailyBill> bills = computeDailyBillRepo.findAll(param.buildSpecification());
		BigDecimal rent = BigDecimal.ZERO;
		BigDecimal electricity = BigDecimal.ZERO;
		BigDecimal fee = BigDecimal.ZERO;
		BigDecimal netAmount = BigDecimal.ZERO;
		BigDecimal balanceChange = BigDecimal.ZERO;
		BigDecimal debtChange = BigDecimal.ZERO;
		for (ComputeDailyBill bill : bills) {
			rent = rent.add(bill.getRent() == null ? BigDecimal.ZERO : bill.getRent());
			electricity = electricity.add(bill.getElectricity() == null ? BigDecimal.ZERO : bill.getElectricity());
			fee = fee.add(bill.getFee() == null ? BigDecimal.ZERO : bill.getFee());
			netAmount = netAmount.add(bill.getNetAmount() == null ? BigDecimal.ZERO : bill.getNetAmount());
			balanceChange = balanceChange
					.add(bill.getBalanceChange() == null ? BigDecimal.ZERO : bill.getBalanceChange());
			debtChange = debtChange.add(bill.getDebtChange() == null ? BigDecimal.ZERO : bill.getDebtChange());
		}

		ComputeDailyBillSubtotalVO vo = new ComputeDailyBillSubtotalVO();
		vo.setBillCount(bills.size());
		vo.setRent(AmountUtils.toYuan(rent));
		vo.setElectricity(AmountUtils.toYuan(electricity));
		vo.setFee(AmountUtils.toYuan(fee));
		vo.setNetAmount(AmountUtils.toYuan(netAmount));
		vo.setBalanceChange(AmountUtils.toYuan(balanceChange));
		vo.setDebtChange(AmountUtils.toYuan(debtChange));
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ExportComputeDailyBillDataVO> findExportData(ComputeDailyBillQueryCondParam param) {
		return ExportComputeDailyBillDataVO.convertFor(computeDailyBillRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("billDay"), Sort.Order.desc("createTime"))));
	}

	/** 单台主机一天的账单：出租中按 24h × 出租率计时长，非出租中按 0 小时（只产生托管费） */
	private ComputeDailyBill buildBill(ComputeHostOrder order, LocalDate day, ComputeBillingConfig config,
			LocalDateTime now) {
		int usagePercent = order.getUsagePercent() == null ? config.getDefaultUsagePercent() : order.getUsagePercent();
		BigDecimal hours = Constant.主机订单状态_出租中.equals(order.getStatus()) ? BigDecimal.valueOf(24L * usagePercent)
				.divide(BigDecimal.valueOf(100), Constant.算力金额小数位数, RoundingMode.HALF_UP)
				: BigDecimal.ZERO.setScale(Constant.算力金额小数位数);

		BigDecimal hourlyRate = order.getHourlyRate() == null ? BigDecimal.ZERO : order.getHourlyRate();
		BigDecimal powerKw = order.getPowerKw() == null ? BigDecimal.ZERO : order.getPowerKw();
		BigDecimal dailyFee = order.getDailyFee() == null ? BigDecimal.ZERO : order.getDailyFee();

		BigDecimal rent = hourlyRate.multiply(hours).setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal electricity = powerKw.multiply(hours).multiply(config.getElectricityPrice())
				.setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal fee = dailyFee.setScale(Constant.算力金额小数位数, RoundingMode.HALF_UP);
		BigDecimal netAmount = rent.subtract(electricity).subtract(fee).setScale(Constant.算力金额小数位数,
				RoundingMode.HALF_UP);

		ComputeDailyBill bill = new ComputeDailyBill();
		bill.setId(IdUtils.getId());
		bill.setMemberAccountId(order.getMemberAccountId());
		bill.setOrderId(order.getId());
		bill.setOrderNo(order.getOrderNo());
		bill.setBillDay(day);
		bill.setHours(hours);
		bill.setHourlyRate(hourlyRate);
		bill.setRent(rent);
		bill.setElectricity(electricity);
		bill.setFee(fee);
		bill.setNetAmount(netAmount);
		bill.setCreateTime(now);
		return bill;
	}

	/** 净收益落账：负数扣到 0 为止并记欠款，正数先抵扣欠款再入账 */
	private void settleToBalance(ComputeDailyBill bill, ComputeHostOrder order) {
		BigDecimal netAmount = bill.getNetAmount();
		BigDecimal debt = order.getDebtAmount() == null ? BigDecimal.ZERO : order.getDebtAmount();

		if (netAmount.signum() >= 0) {
			BigDecimal offset = netAmount.min(debt);
			BigDecimal credit = netAmount.subtract(offset);
			if (credit.signum() > 0) {
				BigDecimal balanceBefore = memberAssetBiz.addAvailable(order.getMemberAccountId(), credit);
				memberAssetChangeLogRepo.save(MemberAssetChangeLog.buildWithDailyIncome(order.getMemberAccountId(),
						balanceBefore, credit, order.getOrderNo(), "日结 " + bill.getBillDay()));
			}
			order.setDebtAmount(debt.subtract(offset));
			bill.setBalanceChange(credit);
			bill.setDebtChange(offset.negate());
			return;
		}

		BigDecimal deficit = netAmount.negate();
		BigDecimal balance = memberAccountRepo.findAvailableBalance(order.getMemberAccountId());
		if (balance == null) {
			throw new BizException("会员账号不存在");
		}
		BigDecimal deduct = balance.min(deficit);
		if (deduct.signum() > 0) {
			BigDecimal balanceBefore = memberAssetBiz.reduceAvailable(order.getMemberAccountId(), deduct);
			memberAssetChangeLogRepo.save(MemberAssetChangeLog.buildWithDailyIncome(order.getMemberAccountId(),
					balanceBefore, deduct.negate(), order.getOrderNo(), "日结 " + bill.getBillDay()));
		}
		BigDecimal added = deficit.subtract(deduct);
		order.setDebtAmount(debt.add(added));
		bill.setBalanceChange(deduct.negate());
		bill.setDebtChange(added);
	}

}
