package com.exchange.statistical.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.exchange.constants.Constant;
import com.exchange.deposit.domain.MemberDepositRecord;
import com.exchange.deposit.param.MemberDepositRecordQueryCondParam;
import com.exchange.deposit.repo.MemberDepositRecordRepo;
import com.exchange.member.domain.MemberAccount;
import com.exchange.member.param.MemberAccountQueryCondParam;
import com.exchange.member.repo.MemberAccountRepo;
import com.exchange.rbac.BackgroundTenantHelper;
import com.exchange.rbac.domain.BackgroundAccount;
import com.exchange.rbac.param.BackgroundAccountQueryCondParam;
import com.exchange.rbac.repo.BackgroundAccountRepo;
import com.exchange.statistical.param.AccountPerformanceSummaryQueryCondParam;
import com.exchange.statistical.vo.AccountPerformanceSummaryVO;
import com.exchange.statistical.vo.EveryTimePerformanceVO;
import com.exchange.statistical.vo.MemberDepositPerformanceVO;
import com.exchange.statistical.vo.MemberWithdrawPerformanceVO;
import com.exchange.statistical.vo.PerformanceVO;
import com.exchange.statistical.vo.ProfitLossPerformanceVO;
import com.exchange.statistical.vo.PromotionPerformanceVO;
import com.exchange.withdraw.domain.MemberWithdrawRecord;
import com.exchange.withdraw.param.MemberWithdrawRecordQueryCondParam;
import com.exchange.withdraw.repo.MemberWithdrawRecordRepo;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;

@Service
public class StatisticalService {

	@Autowired
	private MemberWithdrawRecordRepo memberWithdrawRecordRepo;

	@Autowired
	private MemberDepositRecordRepo memberDepositRecordRepo;

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Autowired
	private BackgroundAccountRepo backgroundAccountRepo;

	@Transactional(readOnly = true)
	public List<AccountPerformanceSummaryVO> findAccountPerformanceSummary(
			AccountPerformanceSummaryQueryCondParam param) {
		String allGroupAccountId = BackgroundTenantHelper.findAllGroupAccountId(param.getBackgroundAccountId());
		Map<String, List<String>> relationshipMap = new HashMap<>();
		Map<String, AccountPerformanceSummaryVO> voMap = new LinkedHashMap<>();
		BackgroundAccount currentAccount = backgroundAccountRepo.getOne(param.getBackgroundAccountId());
		BackgroundAccountQueryCondParam backgroundAccountQueryCondParam = new BackgroundAccountQueryCondParam();
		backgroundAccountQueryCondParam.setIdentity(
				String.join(",", Arrays.asList(Constant.后台账号身份_代理, Constant.后台账号身份_组长, Constant.后台账号身份_员工)));
		if (Constant.后台账号身份_代理.equals(currentAccount.getIdentity())) {
			backgroundAccountQueryCondParam.setAgentAccountId(currentAccount.getId());
		} else if (Constant.后台账号身份_组长.equals(currentAccount.getIdentity())
				|| Constant.后台账号身份_员工.equals(currentAccount.getIdentity())) {
			backgroundAccountQueryCondParam.setId(allGroupAccountId);
		}
		List<BackgroundAccount> backgroundAccounts = backgroundAccountRepo
				.findAll(backgroundAccountQueryCondParam.buildSpecification(), Sort.by(Sort.Order.desc("createTime")));
		for (BackgroundAccount backgroundAccount : backgroundAccounts) {
			AccountPerformanceSummaryVO vo = AccountPerformanceSummaryVO.build(backgroundAccount);
			voMap.put(backgroundAccount.getId(), vo);
			relationshipMap.put(backgroundAccount.getId(), new ArrayList<>());
			if (Constant.后台账号身份_组长.equals(backgroundAccount.getIdentity())) {
				relationshipMap.get(backgroundAccount.getId()).add(backgroundAccount.getAgentAccountId());
			} else if (Constant.后台账号身份_员工.equals(backgroundAccount.getIdentity())) {
				relationshipMap.get(backgroundAccount.getId()).add(backgroundAccount.getAgentAccountId());
				relationshipMap.get(backgroundAccount.getId()).add(backgroundAccount.getGroupLeaderAccountId());
			}
		}

		MemberAccountQueryCondParam memberAccountQueryCondParam = new MemberAccountQueryCondParam();
		memberAccountQueryCondParam.setBackgroundAccountId(allGroupAccountId);
		memberAccountQueryCondParam.setAccountType(Constant.会员账号类型_真实账号);
		memberAccountQueryCondParam.setTimeStart(param.getTimeStart());
		memberAccountQueryCondParam.setTimeEnd(param.getTimeEnd());
		List<MemberAccount> memberAccounts = memberAccountRepo
				.findAll(memberAccountQueryCondParam.buildSpecification());
		for (MemberAccount record : memberAccounts) {
			BackgroundAccount backgroundAccount = record.getBackgroundAccount();
			if (backgroundAccount != null) {
				AccountPerformanceSummaryVO vo = voMap.get(backgroundAccount.getId());
				if (vo != null) {
					vo.addPromotion();
				}
				// 找到对应的上级
				List<String> relationships = relationshipMap.get(record.getBackgroundAccountId());
				if (CollUtil.isNotEmpty(relationships)) {
					for (String higherId : relationships) {
						vo = voMap.get(higherId);
						if (vo != null) {
							vo.addPromotion();
						}
					}
				}
			} else {
				AccountPerformanceSummaryVO vo = voMap.get("unassociatedAgent");
				if (vo == null) {
					vo = AccountPerformanceSummaryVO.buildUnassociatedAgent();
					voMap.put("unassociatedAgent", vo);
				}
				vo.addPromotion();
			}
		}

		MemberDepositRecordQueryCondParam memberDepositRecordQueryCondParam = new MemberDepositRecordQueryCondParam();
		memberDepositRecordQueryCondParam.setBackgroundAccountId(allGroupAccountId);
		memberDepositRecordQueryCondParam.setState(Constant.会员充值记录状态_已转入);
		memberDepositRecordQueryCondParam.setMemberAccountType(Constant.会员账号类型_真实账号);
		memberDepositRecordQueryCondParam.setTimeStart(param.getTimeStart());
		memberDepositRecordQueryCondParam.setTimeEnd(param.getTimeEnd());
		List<MemberDepositRecord> memberDepositRecords = memberDepositRecordRepo
				.findAll(memberDepositRecordQueryCondParam.buildSpecification());
		for (MemberDepositRecord record : memberDepositRecords) {
			MemberAccount memberAccount = record.getMemberAccount();
			BackgroundAccount backgroundAccount = memberAccount.getBackgroundAccount();
			if (backgroundAccount != null) {
				AccountPerformanceSummaryVO vo = voMap.get(backgroundAccount.getId());
				if (vo != null) {
					vo.addDeposit(record.getEntryAmount());
				}
				// 找到对应的上级
				List<String> relationships = relationshipMap.get(memberAccount.getBackgroundAccountId());
				if (CollUtil.isNotEmpty(relationships)) {
					for (String higherId : relationships) {
						vo = voMap.get(higherId);
						if (vo != null) {
							vo.addDeposit(record.getEntryAmount());
						}
					}
				}
			} else {
				AccountPerformanceSummaryVO vo = voMap.get("unassociatedAgent");
				if (vo == null) {
					vo = AccountPerformanceSummaryVO.buildUnassociatedAgent();
					voMap.put("unassociatedAgent", vo);
				}
				vo.addDeposit(record.getEntryAmount());
			}
		}

		MemberWithdrawRecordQueryCondParam memberWithdrawRecordQueryCondParam = new MemberWithdrawRecordQueryCondParam();
		memberWithdrawRecordQueryCondParam.setBackgroundAccountId(allGroupAccountId);
		memberWithdrawRecordQueryCondParam.setState(Constant.会员提现记录状态_已转出);
		memberWithdrawRecordQueryCondParam.setMemberAccountType(Constant.会员账号类型_真实账号);
		memberWithdrawRecordQueryCondParam.setTimeStart(param.getTimeStart());
		memberWithdrawRecordQueryCondParam.setTimeEnd(param.getTimeEnd());
		List<MemberWithdrawRecord> memberWithdrawRecords = memberWithdrawRecordRepo
				.findAll(memberWithdrawRecordQueryCondParam.buildSpecification());
		for (MemberWithdrawRecord record : memberWithdrawRecords) {
			MemberAccount memberAccount = record.getMemberAccount();
			BackgroundAccount backgroundAccount = memberAccount.getBackgroundAccount();
			if (backgroundAccount != null) {
				AccountPerformanceSummaryVO vo = voMap.get(backgroundAccount.getId());
				if (vo != null) {
					vo.addWithdraw(record.getCreditedAmount());
				}
				// 找到对应的上级
				List<String> relationships = relationshipMap.get(memberAccount.getBackgroundAccountId());
				if (CollUtil.isNotEmpty(relationships)) {
					for (String higherId : relationships) {
						vo = voMap.get(higherId);
						if (vo != null) {
							vo.addWithdraw(record.getCreditedAmount());
						}
					}
				}
			} else {
				AccountPerformanceSummaryVO vo = voMap.get("unassociatedAgent");
				if (vo == null) {
					vo = AccountPerformanceSummaryVO.buildUnassociatedAgent();
					voMap.put("unassociatedAgent", vo);
				}
				vo.addWithdraw(record.getCreditedAmount());
			}
		}
		return AccountPerformanceSummaryVO.buildTree(new ArrayList<>(voMap.values()), currentAccount.getIdentity());
	}

	@Transactional(readOnly = true)
	public List<EveryTimePerformanceVO> findEveryTimePerformance(String backgroundAccountId) {
		Map<String, EveryTimePerformanceVO> voMap = new LinkedHashMap<>();
		Date timeStart = DateUtil.beginOfDay(new Date()).toJdkDate();
		Date timeEnd = new Date();
		List<DateTime> rangeToList = DateUtil.rangeToList(timeStart, timeEnd, DateField.HOUR_OF_DAY);
		for (DateTime dateTime : rangeToList) {
			String format = DateUtil.format(dateTime, "H");
			EveryTimePerformanceVO vo = new EveryTimePerformanceVO();
			vo.setTime(format + "-" + (Integer.parseInt(format) + 1) + "点");
			voMap.put(format, vo);
		}
		MemberAccountQueryCondParam memberAccountQueryCondParam = new MemberAccountQueryCondParam();
		memberAccountQueryCondParam
				.setBackgroundAccountId(BackgroundTenantHelper.findAllGroupAccountId(backgroundAccountId));
		memberAccountQueryCondParam.setTimeStart(timeStart);
		memberAccountQueryCondParam.setTimeEnd(timeEnd);
		memberAccountQueryCondParam.setAccountType(Constant.会员账号类型_真实账号);
		List<MemberAccount> memberAccounts = memberAccountRepo
				.findAll(memberAccountQueryCondParam.buildSpecification());
		for (MemberAccount record : memberAccounts) {
			String time = DateUtil.format(record.getCreateTime(), "H");
			EveryTimePerformanceVO vo = voMap.get(time);
			vo.setPromotion(vo.getPromotion() + 1);
		}

		MemberDepositRecordQueryCondParam memberDepositRecordQueryCondParam = new MemberDepositRecordQueryCondParam();
		memberDepositRecordQueryCondParam
				.setBackgroundAccountId(BackgroundTenantHelper.findAllGroupAccountId(backgroundAccountId));
		memberDepositRecordQueryCondParam.setState(Constant.会员充值记录状态_已转入);
		memberDepositRecordQueryCondParam.setMemberAccountType(Constant.会员账号类型_真实账号);
		memberDepositRecordQueryCondParam.setTimeStart(timeStart);
		memberDepositRecordQueryCondParam.setTimeEnd(timeEnd);
		List<MemberDepositRecord> memberDepositRecords = memberDepositRecordRepo
				.findAll(memberDepositRecordQueryCondParam.buildSpecification());
		for (MemberDepositRecord record : memberDepositRecords) {
			if (record.getEntryAmount() == null) {
				continue;
			}
			String time = DateUtil.format(record.getSubmitTime(), "H");
			EveryTimePerformanceVO vo = voMap.get(time);
			vo.setDeposit(NumberUtil.round(vo.getDeposit() + record.getEntryAmount(), 6).doubleValue());
			vo.setProfitLoss(NumberUtil.round(vo.getProfitLoss() + record.getEntryAmount(), 6).doubleValue());
		}

		MemberWithdrawRecordQueryCondParam memberWithdrawRecordQueryCondParam = new MemberWithdrawRecordQueryCondParam();
		memberWithdrawRecordQueryCondParam
				.setBackgroundAccountId(BackgroundTenantHelper.findAllGroupAccountId(backgroundAccountId));
		memberWithdrawRecordQueryCondParam.setState(Constant.会员提现记录状态_已转出);
		memberWithdrawRecordQueryCondParam.setMemberAccountType(Constant.会员账号类型_真实账号);
		memberWithdrawRecordQueryCondParam.setTimeStart(timeStart);
		memberWithdrawRecordQueryCondParam.setTimeEnd(timeEnd);
		List<MemberWithdrawRecord> memberWithdrawRecords = memberWithdrawRecordRepo
				.findAll(memberWithdrawRecordQueryCondParam.buildSpecification());
		for (MemberWithdrawRecord record : memberWithdrawRecords) {
			String time = DateUtil.format(record.getSubmitTime(), "H");
			EveryTimePerformanceVO vo = voMap.get(time);
			vo.setWithdraw(NumberUtil.round(vo.getWithdraw() + record.getCreditedAmount(), 6).doubleValue());
			vo.setProfitLoss(NumberUtil.round(vo.getProfitLoss() - record.getCreditedAmount(), 6).doubleValue());
		}
		return new ArrayList<>(voMap.values());
	}

	@Transactional(readOnly = true)
	public PerformanceVO findPerformance(String backgroundAccountId) {
		PromotionPerformanceVO promotion = findPromotionPerformance(backgroundAccountId);
		MemberDepositPerformanceVO deposit = findMemberDepositPerformance(backgroundAccountId);
		MemberWithdrawPerformanceVO withdraw = findMemberWithdrawPerformance(backgroundAccountId);
		ProfitLossPerformanceVO profitLoss = new ProfitLossPerformanceVO();
		profitLoss.setTodayVal(NumberUtil.round(deposit.getTodayVal() - withdraw.getTodayVal(), 6).doubleValue());
		profitLoss.setYesterdayVal(
				NumberUtil.round(deposit.getYesterdayVal() - withdraw.getYesterdayVal(), 6).doubleValue());
		profitLoss.setMonthVal(NumberUtil.round(deposit.getMonthVal() - withdraw.getMonthVal(), 6).doubleValue());
		profitLoss.setTotalVal(NumberUtil.round(deposit.getTotalVal() - withdraw.getTotalVal(), 6).doubleValue());

		return PerformanceVO.build(promotion, deposit, withdraw, profitLoss);
	}

	@Transactional(readOnly = true)
	public PromotionPerformanceVO findPromotionPerformance(String backgroundAccountId) {
		String today = DateUtil.format(new Date(), DatePattern.NORM_DATE_PATTERN);
		String yesterday = DateUtil.format(DateUtil.yesterday().toJdkDate(), DatePattern.NORM_DATE_PATTERN);
		Set<String> currentMonthDaySet = new HashSet<>();
		List<DateTime> rangeToList = DateUtil.rangeToList(DateUtil.beginOfMonth(new Date()), new Date(),
				DateField.DAY_OF_YEAR);
		for (DateTime dateTime : rangeToList) {
			String format = DateUtil.format(dateTime, DatePattern.NORM_DATE_PATTERN);
			currentMonthDaySet.add(format);
		}
		MemberAccountQueryCondParam param = new MemberAccountQueryCondParam();
		param.setBackgroundAccountId(BackgroundTenantHelper.findAllGroupAccountId(backgroundAccountId));
		param.setAccountType(Constant.会员账号类型_真实账号);
		PromotionPerformanceVO vo = new PromotionPerformanceVO();
		List<MemberAccount> records = memberAccountRepo.findAll(param.buildSpecification());
		for (MemberAccount record : records) {
			String date = DateUtil.format(record.getCreateTime(), DatePattern.NORM_DATE_PATTERN);
			if (today.equals(date)) {
				vo.setTodayVal(vo.getTodayVal() + 1);
			}
			if (yesterday.equals(date)) {
				vo.setYesterdayVal(vo.getYesterdayVal() + 1);
			}
			if (currentMonthDaySet.contains(date)) {
				vo.setMonthVal(vo.getMonthVal() + 1);
			}
			vo.setTotalVal(vo.getTotalVal() + 1);
		}
		return vo;
	}

	@Transactional(readOnly = true)
	public MemberDepositPerformanceVO findMemberDepositPerformance(String backgroundAccountId) {
		String today = DateUtil.format(new Date(), DatePattern.NORM_DATE_PATTERN);
		String yesterday = DateUtil.format(DateUtil.yesterday().toJdkDate(), DatePattern.NORM_DATE_PATTERN);
		Set<String> currentMonthDaySet = new HashSet<>();
		List<DateTime> rangeToList = DateUtil.rangeToList(DateUtil.beginOfMonth(new Date()), new Date(),
				DateField.DAY_OF_YEAR);
		for (DateTime dateTime : rangeToList) {
			String format = DateUtil.format(dateTime, DatePattern.NORM_DATE_PATTERN);
			currentMonthDaySet.add(format);
		}
		MemberDepositRecordQueryCondParam param = new MemberDepositRecordQueryCondParam();
		param.setBackgroundAccountId(BackgroundTenantHelper.findAllGroupAccountId(backgroundAccountId));
		param.setState(Constant.会员充值记录状态_已转入);
		param.setMemberAccountType(Constant.会员账号类型_真实账号);
		MemberDepositPerformanceVO vo = new MemberDepositPerformanceVO();
		List<MemberDepositRecord> records = memberDepositRecordRepo.findAll(param.buildSpecification());
		for (MemberDepositRecord record : records) {
			String date = DateUtil.format(record.getSubmitTime(), DatePattern.NORM_DATE_PATTERN);
			if (today.equals(date)) {
				vo.setTodayVal(NumberUtil.round(vo.getTodayVal() + record.getEntryAmount(), 6).doubleValue());
			}
			if (yesterday.equals(date)) {
				vo.setYesterdayVal(NumberUtil.round(vo.getYesterdayVal() + record.getEntryAmount(), 6).doubleValue());
			}
			if (currentMonthDaySet.contains(date)) {
				vo.setMonthVal(NumberUtil.round(vo.getMonthVal() + record.getEntryAmount(), 6).doubleValue());
			}
			vo.setTotalVal(NumberUtil.round(vo.getTotalVal() + record.getEntryAmount(), 6).doubleValue());
		}
		return vo;
	}

	@Transactional(readOnly = true)
	public MemberWithdrawPerformanceVO findMemberWithdrawPerformance(String backgroundAccountId) {
		String today = DateUtil.format(new Date(), DatePattern.NORM_DATE_PATTERN);
		String yesterday = DateUtil.format(DateUtil.yesterday().toJdkDate(), DatePattern.NORM_DATE_PATTERN);
		Set<String> currentMonthDaySet = new HashSet<>();
		List<DateTime> rangeToList = DateUtil.rangeToList(DateUtil.beginOfMonth(new Date()), new Date(),
				DateField.DAY_OF_YEAR);
		for (DateTime dateTime : rangeToList) {
			String format = DateUtil.format(dateTime, DatePattern.NORM_DATE_PATTERN);
			currentMonthDaySet.add(format);
		}
		MemberWithdrawRecordQueryCondParam param = new MemberWithdrawRecordQueryCondParam();
		param.setBackgroundAccountId(BackgroundTenantHelper.findAllGroupAccountId(backgroundAccountId));
		param.setState(Constant.会员提现记录状态_已转出);
		param.setMemberAccountType(Constant.会员账号类型_真实账号);
		MemberWithdrawPerformanceVO vo = new MemberWithdrawPerformanceVO();
		List<MemberWithdrawRecord> records = memberWithdrawRecordRepo.findAll(param.buildSpecification());
		for (MemberWithdrawRecord record : records) {
			String date = DateUtil.format(record.getSubmitTime(), DatePattern.NORM_DATE_PATTERN);
			if (today.equals(date)) {
				vo.setTodayVal(NumberUtil.round(vo.getTodayVal() + record.getCreditedAmount(), 6).doubleValue());
			}
			if (yesterday.equals(date)) {
				vo.setYesterdayVal(
						NumberUtil.round(vo.getYesterdayVal() + record.getCreditedAmount(), 6).doubleValue());
			}
			if (currentMonthDaySet.contains(date)) {
				vo.setMonthVal(NumberUtil.round(vo.getMonthVal() + record.getCreditedAmount(), 6).doubleValue());
			}
			vo.setTotalVal(NumberUtil.round(vo.getTotalVal() + record.getCreditedAmount(), 6).doubleValue());
		}
		return vo;
	}

}
