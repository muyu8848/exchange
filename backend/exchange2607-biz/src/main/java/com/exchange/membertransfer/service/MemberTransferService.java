package com.c2cpay.membertransfer.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

import com.c2cpay.common.exception.BizException;
import com.c2cpay.common.googleauth.GoogleAuthenticator;
import com.c2cpay.common.utils.AmountUtils;
import com.c2cpay.common.utils.PwdUtils;
import com.c2cpay.common.vo.PageResult;
import com.c2cpay.log.domain.MemberBalanceChangeLog;
import com.c2cpay.log.repo.MemberBalanceChangeLogRepo;
import com.c2cpay.member.domain.MemberAccount;
import com.c2cpay.member.repo.MemberAccountRepo;
import com.c2cpay.member.service.MemberBalanceBiz;
import com.c2cpay.membertransfer.domain.MemberTransferOrder;
import com.c2cpay.membertransfer.param.MemberTransferParam;
import com.c2cpay.membertransfer.param.MemberTransferQueryCondParam;
import com.c2cpay.membertransfer.repo.MemberTransferOrderRepo;
import com.c2cpay.membertransfer.vo.AdminMemberTransferOrderVO;
import com.c2cpay.membertransfer.vo.ExportMemberTransferOrderDataVO;
import com.c2cpay.membertransfer.vo.LookupReceiverVO;
import com.c2cpay.membertransfer.vo.MemberReceiveQrVO;
import com.c2cpay.membertransfer.vo.MemberTransferOrderVO;
import com.c2cpay.membertransfer.vo.MemberTransferSubtotalVO;
import com.c2cpay.notification.service.MemberNotificationBiz;
import com.c2cpay.setting.domain.MemberTransferSetting;
import com.c2cpay.setting.domain.SystemSetting;
import com.c2cpay.setting.repo.MemberTransferSettingRepo;
import com.c2cpay.setting.repo.SystemSettingRepo;
import com.c2cpay.setting.vo.MemberTransferSettingVO;
import com.zengtengpeng.annotation.Lock;

import cn.hutool.core.util.StrUtil;

@Validated
@Service
public class MemberTransferService {
	
	@Autowired
	private MemberBalanceBiz memberBalanceBiz;
	
	@Autowired
	private MemberNotificationBiz memberNotificationBiz;

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Autowired
	private MemberTransferOrderRepo memberTransferOrderRepo;

	@Autowired
	private MemberBalanceChangeLogRepo memberBalanceChangeLogRepo;

	@Autowired
	private MemberTransferSettingRepo memberTransferSettingRepo;

	@Autowired
	private SystemSettingRepo systemSettingRepo;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public MemberTransferSettingVO getMemberTransferSetting() {
		return MemberTransferSettingVO.convertFor(getSetting());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public String getReceiveQrContent(@NotBlank String memberId) {
		return getReceiveQr(memberId).getDeepLink();
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public MemberReceiveQrVO getReceiveQr(@NotBlank String memberId) {
		MemberAccount member = memberAccountRepo.getOne(memberId);
		SystemSetting systemSetting = systemSettingRepo.findTopByOrderByLatelyUpdateTime();
		String appSchema = systemSetting != null ? systemSetting.getAppSchema() : "";
		if (StrUtil.isBlank(appSchema)) {
			throw new BizException("APP Schema未配置");
		}
		MemberReceiveQrVO vo = new MemberReceiveQrVO();
		vo.setWalletAddr(member.getWalletAddr());
		vo.setDeepLink(appSchema + "://memberTransfer?walletAddr=" + member.getWalletAddr());
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public LookupReceiverVO lookupReceiver(@NotBlank String walletAddr, @NotBlank String fromMemberId) {
		MemberAccount receiver = memberAccountRepo.findTopByWalletAddrAndDeletedFlagIsFalse(walletAddr);
		if (receiver == null) {
			return LookupReceiverVO.invalid();
		}
		if (receiver.getId().equals(fromMemberId)) {
			throw new BizException("不能转账给自己");
		}
		try {
			receiver.validBasicRisk();
		} catch (BizException e) {
			return LookupReceiverVO.invalid();
		}
		return LookupReceiverVO.build(receiver.getWalletAddr(), maskNickName(receiver.getNickName()));
	}

	@Lock(keys = "'memberTransfer' + #param.fromMemberId")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public String transfer(@Valid MemberTransferParam param) {
		MemberTransferSetting setting = getSetting();
		if (!Boolean.TRUE.equals(setting.getTransferFun())) {
			throw new BizException("转账功能已关闭");
		}

		MemberAccount fromMember = memberAccountRepo.getOne(param.getFromMemberId());
		fromMember.validBasicRisk();
		if (!PwdUtils.pwdVerify(param.getPayPwd(), fromMember.getPayPwd())) {
			throw new BizException("支付密码不正确");
		}

		MemberAccount toMember = memberAccountRepo.findTopByWalletAddrAndDeletedFlagIsFalse(param.getToWalletAddr());
		if (toMember == null) {
			throw new BizException("收款钱包地址无效");
		}
		if (toMember.getId().equals(fromMember.getId())) {
			throw new BizException("不能转账给自己");
		}
		toMember.validBasicRisk();

		BigDecimal amount = param.getAmount();
		if (amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BizException("转账金额必须大于0");
		}
		if (setting.getMinAmount() != null && amount.compareTo(setting.getMinAmount()) < 0) {
			throw new BizException("单笔最低转账金额为" + setting.getMinAmount());
		}
		if (setting.getMaxAmount() != null && amount.compareTo(setting.getMaxAmount()) > 0) {
			throw new BizException("单笔最高转账金额为" + setting.getMaxAmount());
		}

		validateGoogleAuth(fromMember, amount, setting, param.getGoogleVerCode());

		BigDecimal fee = BigDecimal.ZERO;
		if (setting.getFeeRate() != null && setting.getFeeRate() > 0) {
			fee = AmountUtils.percentOf(amount, BigDecimal.valueOf(setting.getFeeRate()));
		}
		BigDecimal totalDebit = amount.add(fee);
		validateDailyLimit(param.getFromMemberId(), totalDebit, setting);

		BigDecimal forbid = memberAccountRepo.findForbidSellBalance(fromMember.getId());
		BigDecimal sell = memberAccountRepo.findSellBalance(fromMember.getId());
		if (AmountUtils.add(forbid, sell).compareTo(totalDebit) < 0) {
			throw new BizException("余额不足");
		}

		MemberTransferOrder order = param.convertToPo(toMember.getId(), fee);
		memberTransferOrderRepo.save(order);

		BigDecimal balanceBefore = memberBalanceBiz.reduceBalanceForTransfer(fromMember.getId(), totalDebit);
		memberBalanceChangeLogRepo
				.save(MemberBalanceChangeLog.buildWithMemberTransferOut(fromMember.getId(), balanceBefore, order));

		memberBalanceBiz.addForbidSellBalance(toMember.getId(), amount);
		balanceBefore = memberBalanceBiz.addBalance(toMember.getId(), amount);
		memberBalanceChangeLogRepo
				.save(MemberBalanceChangeLog.buildWithMemberTransferIn(toMember.getId(), balanceBefore, order));

		memberNotificationBiz.notifyMemberTransfer(order);

		return order.getOrderNo();
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<MemberTransferOrderVO> findByPage(@Valid MemberTransferQueryCondParam param) {
		Page<MemberTransferOrder> result = memberTransferOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(),
						Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id"))));
		return new PageResult<>(MemberTransferOrderVO.convertFor(result.getContent(), param.getMemberId()),
				param.getPageNum(), param.getPageSize(), result.getTotalElements());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public MemberTransferOrderVO getDetail(@NotBlank String id, @NotBlank String memberId) {
		MemberTransferOrder order = memberTransferOrderRepo.getOne(id);
		if (order == null) {
			throw new BizException("订单不存在");
		}
		if (!memberId.equals(order.getFromMemberId()) && !memberId.equals(order.getToMemberId())) {
			throw new BizException("无权查看该订单");
		}
		return MemberTransferOrderVO.convertFor(order, memberId);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<AdminMemberTransferOrderVO> findAdminByPage(@Valid MemberTransferQueryCondParam param) {
		Page<MemberTransferOrder> result = memberTransferOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(),
						Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id"))));
		return new PageResult<>(AdminMemberTransferOrderVO.convertFor(result.getContent()), param.getPageNum(),
				param.getPageSize(), result.getTotalElements());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public AdminMemberTransferOrderVO getAdminDetail(@NotBlank String id) {
		MemberTransferOrder order = memberTransferOrderRepo.getOne(id);
		if (order == null) {
			throw new BizException("订单不存在");
		}
		return AdminMemberTransferOrderVO.convertFor(order);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public MemberTransferSubtotalVO subtotal(MemberTransferQueryCondParam param) {
		MemberTransferSubtotalVO vo = new MemberTransferSubtotalVO();
		List<MemberTransferOrder> orders = memberTransferOrderRepo.findAll(param.buildSpecification());
		vo.setOrderCount((long) orders.size());
		for (MemberTransferOrder order : orders) {
			vo.setAmount(AmountUtils.add(vo.getAmount(), order.getAmount()));
			vo.setFee(AmountUtils.add(vo.getFee(), order.getFee() != null ? order.getFee() : BigDecimal.ZERO));
		}
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ExportMemberTransferOrderDataVO> findExportData(MemberTransferQueryCondParam param) {
		List<MemberTransferOrder> orders = memberTransferOrderRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id")));
		return ExportMemberTransferOrderDataVO.convertFor(orders);
	}

	private void validateGoogleAuth(MemberAccount fromMember, BigDecimal amount, MemberTransferSetting setting,
			String googleVerCode) {
		if (setting.getGoogleVerifyMinAmount() == null
				|| setting.getGoogleVerifyMinAmount().compareTo(BigDecimal.ZERO) <= 0) {
			return;
		}
		if (amount.compareTo(setting.getGoogleVerifyMinAmount()) < 0) {
			return;
		}
		if (fromMember.getGoogleAuthBindTime() == null) {
			throw new BizException("大额转账请先绑定谷歌验证器");
		}
		if (StrUtil.isBlank(googleVerCode)) {
			throw new BizException("请输入谷歌验证码");
		}
		if (!GoogleAuthenticator.checkCode(fromMember.getGoogleSecretKey(), googleVerCode,
				System.currentTimeMillis())) {
			throw new BizException("谷歌验证码不正确");
		}
	}

	private void validateDailyLimit(String fromMemberId, BigDecimal totalDebit, MemberTransferSetting setting) {
		LocalDateTime dayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
		LocalDateTime dayEnd = dayStart.plusDays(1);
		if (setting.getDailyCountLimit() != null && setting.getDailyCountLimit() > 0) {
			long count = memberTransferOrderRepo.countByFromMemberIdAndCreateTimeGreaterThanEqualAndCreateTimeLessThan(
					fromMemberId, dayStart, dayEnd);
			if (count >= setting.getDailyCountLimit()) {
				throw new BizException("今日转账笔数已达上限");
			}
		}
		if (setting.getDailyAmountLimit() != null && setting.getDailyAmountLimit().compareTo(BigDecimal.ZERO) > 0) {
			BigDecimal used = memberTransferOrderRepo.sumOutDebitByFromMemberIdAndCreateTimeBetween(fromMemberId,
					dayStart, dayEnd);
			if (AmountUtils.add(used, totalDebit).compareTo(setting.getDailyAmountLimit()) > 0) {
				throw new BizException("今日转账金额已达上限");
			}
		}
	}

	private MemberTransferSetting getSetting() {
		MemberTransferSetting setting = memberTransferSettingRepo.findTopByOrderByLatelyUpdateTime();
		if (setting == null) {
			setting = MemberTransferSetting.build();
		}
		return setting;
	}

	private String maskNickName(String nickName) {
		if (StrUtil.isBlank(nickName)) {
			return "—";
		}
		if (nickName.length() <= 2) {
			return nickName.charAt(0) + "*";
		}
		return nickName.charAt(0) + "***" + nickName.charAt(nickName.length() - 1);
	}

}
