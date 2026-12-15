package com.c2cpay.payout.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.validation.annotation.Validated;

import com.c2cpay.common.exception.BizException;
import com.c2cpay.common.utils.AmountUtils;
import com.c2cpay.common.utils.IpWhiteList;
import com.c2cpay.common.vo.AsynNoticeResult;
import com.c2cpay.common.vo.PageResult;
import com.c2cpay.constants.Constant;
import com.c2cpay.log.domain.MemberBalanceChangeLog;
import com.c2cpay.log.domain.MerchantBalanceChangeLog;
import com.c2cpay.log.repo.MemberBalanceChangeLogRepo;
import com.c2cpay.log.repo.MerchantBalanceChangeLogRepo;
import com.c2cpay.member.domain.MemberAccount;
import com.c2cpay.member.repo.MemberAccountRepo;
import com.c2cpay.member.service.MemberBalanceBiz;
import com.c2cpay.merchant.domain.Merchant;
import com.c2cpay.merchant.repo.MerchantRepo;
import com.c2cpay.merchant.service.AgentProfitSettlementBiz;
import com.c2cpay.merchant.service.AgentProfitStatisticalBiz;
import com.c2cpay.merchant.service.MerchantBalanceBiz;
import com.c2cpay.payout.domain.PayoutOrder;
import com.c2cpay.payout.param.ApiFindPayoutOrderInfoParam;
import com.c2cpay.payout.param.ApiPayoutParam;
import com.c2cpay.payout.param.PayoutOrderQueryCondParam;
import com.c2cpay.payout.param.PayoutParam;
import com.c2cpay.payout.repo.PayoutOrderRepo;
import com.c2cpay.payout.vo.ApiFindPayoutOrderInfoVO;
import com.c2cpay.payout.vo.ExportLowerMerchantPayoutOrderDataVO;
import com.c2cpay.payout.vo.ExportMerchantPayoutOrderDataVO;
import com.c2cpay.payout.vo.ExportPayoutOrderDataVO;
import com.c2cpay.payout.vo.LowerMerchantPayoutOrderVO;
import com.c2cpay.payout.vo.MerchantPayoutOrderVO;
import com.c2cpay.payout.vo.PayoutOrderSubtotalVO;
import com.c2cpay.payout.vo.PayoutOrderVO;
import com.zengtengpeng.annotation.Lock;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestAlgorithm;
import cn.hutool.crypto.digest.Digester;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Validated
@Service
public class PayoutOrderService {

	@Autowired
	private RedissonClient redissonClient;

	@Autowired
	private MemberBalanceBiz memberBalanceBiz;

	@Autowired
	private MerchantBalanceBiz merchantBalanceBiz;

	@Autowired
	private AgentProfitSettlementBiz agentProfitSettlementBiz;

	@Autowired
	private AgentProfitStatisticalBiz agentProfitStatisticalBiz;

	@Autowired
	private MemberAccountRepo memberRepo;

	@Autowired
	private MerchantRepo merchantRepo;

	@Autowired
	private PayoutOrderRepo payoutOrderRepo;

	@Autowired
	private MemberBalanceChangeLogRepo memberBalanceChangeLogRepo;

	@Autowired
	private MerchantBalanceChangeLogRepo merchantBalanceChangeLogRepo;

	@Lock(keys = "'payoutAsynNotice' + #orderNo")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public AsynNoticeResult payoutAsynNotice(@NotBlank String orderNo) {
		PayoutOrder order = payoutOrderRepo.getOne(orderNo);
		if (!(Constant.出款订单状态_已完成.equals(order.getStatus()))) {
			throw new BizException("只有已完成的订单才能进行异步通知");
		}
		if (Constant.通知状态_无需通知.equals(order.getNoticeStatus())) {
			log.warn("该订单无需通知;订单号为{}", orderNo);
			return AsynNoticeResult.fail();
		}
		if (Constant.通知状态_通知成功.equals(order.getNoticeStatus())) {
			log.warn("订单已通知成功,无需重复通知;订单号为{}", orderNo);
			return AsynNoticeResult.fail();
		}

		Merchant merchant = order.getMerchant();
		String status = Constant.出款订单状态_已完成.equals(order.getStatus()) ? Constant.支付成功 : Constant.支付失败;
		String sign = MessageFormat.format("amount={0}&dealTime={1}&merchantNum={2}&orderNo={3}&status={4}&key={5}",
				new DecimalFormat("#.##").format(order.getAmount()),
				DateUtil.format(order.getDealTime(), DatePattern.NORM_DATETIME_PATTERN), merchant.getUserName(),
				order.getMerchantOrderNo(), status, merchant.getApiSecretKey());
		sign = new Digester(DigestAlgorithm.MD5).digestHex(sign);
		Map<String, Object> paramMap = new HashMap<>();
		paramMap.put("merchantNum", merchant.getUserName());
		paramMap.put("orderNo", order.getMerchantOrderNo());
		paramMap.put("amount", new DecimalFormat("#.##").format(order.getAmount()));
		paramMap.put("status", status);
		paramMap.put("dealTime", DateUtil.format(order.getDealTime(), DatePattern.NORM_DATETIME_PATTERN));
		paramMap.put("sign", sign);
		String result = "fail";
		boolean exceptionFlag = false;
		// 通知3次
		for (int i = 0; i < 3; i++) {
			try {
				result = HttpUtil.post(order.getNotifyUrl(), paramMap, 3500 + (i * 1000));
				if (Constant.通知成功返回值.equals(result)) {
					exceptionFlag = false;
					break;
				}
			} catch (Exception e) {
				exceptionFlag = true;
				result = e.getMessage();
				log.error(MessageFormat.format("异步通知地址请求异常,订单号为{0}", orderNo), e);
				break;
			}
		}
		if (exceptionFlag) {
			return AsynNoticeResult.build(false, order.getNotifyUrl(), JSONUtil.toJsonStr(paramMap), result);
		}
		payoutOrderRepo.updateNoticeStatus(Constant.通知成功返回值.equals(result) ? Constant.通知状态_通知成功 : Constant.通知状态_通知失败,
				LocalDateTime.now(), order.getId());
		return AsynNoticeResult.build(Constant.通知成功返回值.equals(result), order.getNotifyUrl(),
				JSONUtil.toJsonStr(paramMap), result);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ApiFindPayoutOrderInfoVO findPayoutOrderInfo(@Valid ApiFindPayoutOrderInfoParam param) {
		Merchant merchant = merchantRepo.findByUserNameAndDeletedFlagIsFalse(param.getMerchantNum());
		Merchant.validMerchant(merchant);
		param.validSign(merchant.getApiSecretKey());
		PayoutOrder order = payoutOrderRepo.findTopByMerchantIdAndMerchantOrderNo(merchant.getId(), param.getOrderNo());
		if (order == null) {
			throw new BizException("订单不存在");
		}

		return ApiFindPayoutOrderInfoVO.build(order.getMerchantOrderNo(), order.getStatus(), order.getAmount());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ExportPayoutOrderDataVO> findExportPayoutOrderData(PayoutOrderQueryCondParam param) {
		List<PayoutOrder> result = payoutOrderRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime")));
		return ExportPayoutOrderDataVO.convertFor(result);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ExportMerchantPayoutOrderDataVO> findExportMerchantPayoutOrderData(PayoutOrderQueryCondParam param) {
		List<PayoutOrder> result = payoutOrderRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime")));
		return ExportMerchantPayoutOrderDataVO.convertFor(result);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ExportLowerMerchantPayoutOrderDataVO> findExportLowerMerchantPayoutOrderData(
			PayoutOrderQueryCondParam param) {
		List<PayoutOrder> result = payoutOrderRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime")));
		Map<String, BigDecimal> profitMap = new HashMap<>();
		if (StrUtil.isNotBlank(param.getMerchantAgentId()) && CollectionUtil.isNotEmpty(result)) {
			List<String> orderIds = result.stream().map(PayoutOrder::getId).collect(Collectors.toList());
			profitMap = agentProfitStatisticalBiz.mapAgentProfitByOrderIds(param.getMerchantAgentId(),
					Constant.代理分润订单类型_出款, orderIds);
		}
		return ExportLowerMerchantPayoutOrderDataVO.convertFor(result, profitMap);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PayoutOrderSubtotalVO subtotal(PayoutOrderQueryCondParam param) {
		PayoutOrderSubtotalVO vo = new PayoutOrderSubtotalVO();
		List<PayoutOrder> orders = payoutOrderRepo.findAll(param.buildSpecification());
		List<String> completedOrderIds = new ArrayList<>();
		for (PayoutOrder order : orders) {
			vo.setOrderCount(vo.getOrderCount() + 1);
			if (Constant.出款订单状态_已完成.equals(order.getStatus())) {
				vo.setSuccessAmount(AmountUtils.add(vo.getSuccessAmount(), order.getAmount()));
				vo.setSuccessCount(vo.getSuccessCount() + 1);
				vo.setServiceCharge(AmountUtils.add(vo.getServiceCharge(), order.getServiceCharge()));
				completedOrderIds.add(order.getId());
				if (StrUtil.isBlank(param.getMerchantAgentId()) && order.getMerchantAgentProfit() != null) {
					vo.setMerchantAgentProfit(
							AmountUtils.add(vo.getMerchantAgentProfit(), order.getMerchantAgentProfit()));
				}
			}
		}
		if (StrUtil.isNotBlank(param.getMerchantAgentId()) && CollectionUtil.isNotEmpty(completedOrderIds)) {
			vo.setMerchantAgentProfit(agentProfitStatisticalBiz.sumAgentProfit(param.getMerchantAgentId(),
					Constant.代理分润订单类型_出款, completedOrderIds));
		}
		if (vo.getOrderCount() > 0) {
			vo.setSuccessRate(
					NumberUtil.round((double) vo.getSuccessCount() / vo.getOrderCount() * 100, 1).doubleValue());
		}
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PayoutOrderSubtotalVO merchantSubtotal(PayoutOrderQueryCondParam param) {
		PayoutOrderSubtotalVO vo = subtotal(param);
		vo.setMerchantAgentProfit(BigDecimal.ZERO);
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PayoutOrderSubtotalVO merchantAgentSubtotal(PayoutOrderQueryCondParam param) {
		PayoutOrderSubtotalVO vo = subtotal(param);
		vo.setServiceCharge(BigDecimal.ZERO);
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<LowerMerchantPayoutOrderVO> findLowerMerchantPayoutOrderByPage(PayoutOrderQueryCondParam param) {
		Page<PayoutOrder> result = payoutOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("createTime"))));
		List<LowerMerchantPayoutOrderVO> vos = LowerMerchantPayoutOrderVO.convertFor(result.getContent());
		if (StrUtil.isNotBlank(param.getMerchantAgentId()) && CollectionUtil.isNotEmpty(vos)) {
			List<String> orderIds = result.getContent().stream().map(PayoutOrder::getId).collect(Collectors.toList());
			Map<String, BigDecimal> profitMap = agentProfitStatisticalBiz
					.mapAgentProfitByOrderIds(param.getMerchantAgentId(), Constant.代理分润订单类型_出款, orderIds);
			for (LowerMerchantPayoutOrderVO vo : vos) {
				vo.setMyAgentProfit(profitMap.getOrDefault(vo.getId(), BigDecimal.ZERO));
			}
		}
		PageResult<LowerMerchantPayoutOrderVO> pageResult = new PageResult<>(vos, param.getPageNum(),
				param.getPageSize(), result.getTotalElements());
		return pageResult;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<PayoutOrderVO> findByPage(@Valid PayoutOrderQueryCondParam param) {
		Page<PayoutOrder> result = payoutOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("createTime"))));
		PageResult<PayoutOrderVO> pageResult = new PageResult<>(PayoutOrderVO.convertFor(result.getContent()),
				param.getPageNum(), param.getPageSize(), result.getTotalElements());
		return pageResult;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<MerchantPayoutOrderVO> findMerchantPayoutOrderByPage(@Valid PayoutOrderQueryCondParam param) {
		Page<PayoutOrder> result = payoutOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("createTime"))));
		PageResult<MerchantPayoutOrderVO> pageResult = new PageResult<>(
				MerchantPayoutOrderVO.convertFor(result.getContent()), param.getPageNum(), param.getPageSize(),
				result.getTotalElements());
		return pageResult;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PayoutOrderVO getPayoutOrderManageDetail(@NotBlank String id) {
		PayoutOrder order = payoutOrderRepo.getOne(id);
		if (order == null) {
			throw new BizException("订单不存在");
		}
		return PayoutOrderVO.convertFor(order);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public MerchantPayoutOrderVO getMerchantPayoutOrderDetail(@NotBlank String id, @NotBlank String merchantId) {
		PayoutOrder order = payoutOrderRepo.getOne(id);
		if (order == null) {
			throw new BizException("订单不存在");
		}
		if (!merchantId.equals(order.getMerchantId())) {
			throw new BizException("无权查看该订单");
		}
		return MerchantPayoutOrderVO.convertFor(order);
	}

	@Lock(keys = "'payoutWithManual' + #param.walletAddr")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void payoutWithManual(@Valid PayoutParam param) {
		payout(param);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void merchantPayoutWithApi(@Valid ApiPayoutParam param) {
		Merchant merchant = merchantRepo.findByUserNameAndDeletedFlagIsFalse(param.getMerchantNum());
		Merchant.validMerchant(merchant);
		IpWhiteList.validIpWhiteList(merchant.getApiIpWhiteList(), param.getIpAddr());
		param.validParamAndSign(merchant.getApiSecretKey());

		payout(param.convertToMerchantPayoutParam(merchant.getId()));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void payout(PayoutParam param) {
		Merchant merchant = merchantRepo.getOne(param.getMerchantId());
		merchant.validBasicRisk();
		BigDecimal balance = AmountUtils.subtract(merchant.getBalance(), param.getAmount());
		if (balance.compareTo(BigDecimal.ZERO) < 0) {
			throw new BizException("余额不足");
		}
		BigDecimal serviceCharge = AmountUtils.percentOf(param.getAmount(), merchant.getPayoutRate());
		if (serviceCharge.compareTo(balance) > 0) {
			throw new BizException("余额不足以支付手续费");
		}

		MemberAccount member = memberRepo.findTopByWalletAddrAndDeletedFlagIsFalse(param.getWalletAddr());
		if (member == null) {
			throw new BizException("会员钱包地址无效");
		}
		member.validBasicRisk();

		PayoutOrder order = param.convertToPo(member.getId(), serviceCharge);
		payoutOrderRepo.save(order);

		BigDecimal balanceBefore = merchantBalanceBiz.reduceBalance(merchant.getId(), order.getAmount());
		merchantBalanceChangeLogRepo.save(MerchantBalanceChangeLog.buildWithPayout(balanceBefore, order));

		if (serviceCharge.compareTo(BigDecimal.ZERO) > 0) {
			balanceBefore = merchantBalanceBiz.reduceBalance(merchant.getId(), serviceCharge);
			merchantBalanceChangeLogRepo
					.save(MerchantBalanceChangeLog.buildWithPayoutServiceCharge(balanceBefore, order));
		}
		BigDecimal merchantAgentProfit = agentProfitSettlementBiz.settle(Constant.代理分润订单类型_出款, order.getId(),
				order.getOrderNo(), order.getMerchantId(), order.getAmount(), Constant.代理分润业务类型_出款, "", "出款");
		order.setMerchantAgentProfit(merchantAgentProfit);
		payoutOrderRepo.save(order);

		memberBalanceBiz.addSellBalance(member.getId(), order.getAmount());
		balanceBefore = memberBalanceBiz.addBalance(member.getId(), order.getAmount());
		memberBalanceChangeLogRepo.save(MemberBalanceChangeLog.buildWithMerchantPayoutInto(member.getId(),
				merchant.getId(), balanceBefore, order));

		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

			@Override
			public void afterCommit() {
				redissonClient.getTopic(Constant.出款订单异步通知).publish(order.getId());
			}
		});
	}

}
