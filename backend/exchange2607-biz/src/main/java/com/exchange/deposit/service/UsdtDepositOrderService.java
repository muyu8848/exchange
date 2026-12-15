package com.c2cpay.usdtdeposit.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.c2cpay.common.exception.BizException;
import com.c2cpay.common.utils.AmountUtils;
import com.c2cpay.common.utils.IdUtils;
import com.c2cpay.common.vo.PageResult;
import com.c2cpay.constants.Constant;
import com.c2cpay.log.domain.MemberBalanceChangeLog;
import com.c2cpay.log.repo.MemberBalanceChangeLogRepo;
import com.c2cpay.member.domain.MemberAccount;
import com.c2cpay.member.repo.MemberAccountRepo;
import com.c2cpay.member.service.MemberBalanceBiz;
import com.c2cpay.notification.service.MemberNotificationBiz;
import com.c2cpay.setting.repo.UsdtDepositSettingRepo;
import com.c2cpay.usdtdeposit.domain.UsdtDepositAddress;
import com.c2cpay.usdtdeposit.domain.UsdtDepositChannel;
import com.c2cpay.usdtdeposit.domain.UsdtDepositOrder;
import com.c2cpay.usdtdeposit.param.ConfirmUsdtDepositOrderParam;
import com.c2cpay.usdtdeposit.param.CreateUsdtDepositOrderParam;
import com.c2cpay.usdtdeposit.param.SubmitUsdtDepositTxHashParam;
import com.c2cpay.usdtdeposit.param.UsdtDepositOrderQueryCondParam;
import com.c2cpay.usdtdeposit.repo.UsdtDepositAddressRepo;
import com.c2cpay.usdtdeposit.repo.UsdtDepositChannelRepo;
import com.c2cpay.usdtdeposit.repo.UsdtDepositOrderRepo;
import com.c2cpay.usdtdeposit.vo.AdminUsdtDepositOrderVO;
import com.c2cpay.usdtdeposit.vo.ExportUsdtDepositOrderDataVO;
import com.c2cpay.usdtdeposit.vo.UsdtDepositOrderVO;
import com.c2cpay.usdtdeposit.vo.UsdtDepositSubtotalVO;
import com.zengtengpeng.annotation.Lock;

import cn.hutool.core.util.StrUtil;

@Validated
@Service
public class UsdtDepositOrderService {

	@Autowired
	private RedissonClient redissonClient;

	@Autowired
	private MemberNotificationBiz memberNotificationBiz;

	@Autowired
	private UsdtDepositOrderRepo usdtDepositOrderRepo;

	@Autowired
	private UsdtDepositAddressRepo usdtDepositAddressRepo;

	@Autowired
	private UsdtDepositChannelRepo usdtDepositChannelRepo;

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Autowired
	private MemberBalanceBiz memberBalanceBiz;

	@Autowired
	private MemberBalanceChangeLogRepo memberBalanceChangeLogRepo;

	@Autowired
	private UsdtDepositSettingRepo usdtDepositSettingRepo;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public UsdtDepositOrderVO findMemberOrder(@NotBlank String memberId, @NotBlank String orderId) {
		UsdtDepositOrder order = usdtDepositOrderRepo.getOne(orderId);
		if (!memberId.equals(order.getMemberId())) {
			throw new BizException("无权查看");
		}
		expireIfNeeded(order);
		UsdtDepositOrderVO vo = UsdtDepositOrderVO.convertFor(order);
		enrichOrderVo(vo, order, loadChannelMap(Collections.singletonList(order)));
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<UsdtDepositOrderVO> findMemberByPage(@Valid UsdtDepositOrderQueryCondParam param) {
		param.setMemberId(param.getMemberId());
		expirePendingOrders();
		Page<UsdtDepositOrder> result = usdtDepositOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("createTime"))));
		List<UsdtDepositOrder> orders = result.getContent();
		Map<String, UsdtDepositChannel> channelMap = loadChannelMap(orders);
		List<UsdtDepositOrderVO> vos = new ArrayList<>();
		for (UsdtDepositOrder order : orders) {
			UsdtDepositOrderVO vo = UsdtDepositOrderVO.convertFor(order);
			enrichOrderVo(vo, order, channelMap);
			vos.add(vo);
		}
		return new PageResult<>(vos, param.getPageNum(), param.getPageSize(), result.getTotalElements());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<AdminUsdtDepositOrderVO> findAdminByPage(@Valid UsdtDepositOrderQueryCondParam param) {
		expirePendingOrders();
		Page<UsdtDepositOrder> result = usdtDepositOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("createTime"))));
		List<UsdtDepositOrder> orders = result.getContent();
		Map<String, UsdtDepositChannel> channelMap = loadChannelMap(orders);
		List<AdminUsdtDepositOrderVO> vos = new ArrayList<>();
		for (UsdtDepositOrder order : orders) {
			AdminUsdtDepositOrderVO vo = AdminUsdtDepositOrderVO.convertFor(order);
			enrichOrderVo(vo, order, channelMap);
			vos.add(vo);
		}
		return new PageResult<>(vos, param.getPageNum(), param.getPageSize(), result.getTotalElements());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public AdminUsdtDepositOrderVO findAdminDetail(@NotBlank String id) {
		UsdtDepositOrder order = usdtDepositOrderRepo.getOne(id);
		AdminUsdtDepositOrderVO vo = AdminUsdtDepositOrderVO.convertFor(order);
		enrichOrderVo(vo, order, loadChannelMap(Collections.singletonList(order)));
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public UsdtDepositSubtotalVO subtotal(UsdtDepositOrderQueryCondParam param) {
		expirePendingOrders();
		UsdtDepositSubtotalVO vo = new UsdtDepositSubtotalVO();
		List<UsdtDepositOrder> orders = usdtDepositOrderRepo.findAll(param.buildSpecification());
		for (UsdtDepositOrder order : orders) {
			vo.setOrderCount(vo.getOrderCount() + 1);
			vo.setUsdtAmount(AmountUtils.add(vo.getUsdtAmount(), order.getUsdtAmount()));
			if (Constant.USDT充币订单状态_已完成.equals(order.getStatus())) {
				vo.setSuccessCount(vo.getSuccessCount() + 1);
				vo.setSuccessUsdtAmount(AmountUtils.add(vo.getSuccessUsdtAmount(),
						order.getActualUsdt() != null ? order.getActualUsdt() : order.getUsdtAmount()));
				vo.setPlatformAmount(AmountUtils.add(vo.getPlatformAmount(), order.getPlatformAmount()));
			}
		}
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ExportUsdtDepositOrderDataVO> findExportData(UsdtDepositOrderQueryCondParam param) {
		expirePendingOrders();
		List<UsdtDepositOrder> orders = usdtDepositOrderRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime")));
		return ExportUsdtDepositOrderDataVO.convertFor(orders);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void usdtDepositOrderTimeout() {
		LocalDateTime now = LocalDateTime.now();
		List<UsdtDepositOrder> orders = usdtDepositOrderRepo.findByStatusInAndExpireTimeLessThan(
				Arrays.asList(Constant.USDT充币订单状态_待支付, Constant.USDT充币订单状态_确认中), now);
		for (UsdtDepositOrder order : orders) {
			redissonClient.getTopic(Constant.USDT充币订单超时).publish(order.getId());
		}
	}

	@Lock(keys = "'usdtDepositExpire' + #orderId")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void usdtDepositOrderTimeout(@NotBlank String orderId) {
		UsdtDepositOrder order = usdtDepositOrderRepo.getOne(orderId);
		doExpireOrder(order);
	}

	@Lock(keys = "'usdtDepositCreate' + #param.memberId")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public String createOrder(@Valid CreateUsdtDepositOrderParam param) {
		expirePendingOrders();
		MemberAccount member = memberAccountRepo.getOne(param.getMemberId());
		member.validBasicRisk();

		UsdtDepositChannel channel = usdtDepositChannelRepo.getOne(param.getChannelId());
		if (!Constant.启用状态_启用.equals(channel.getStatus())) {
			throw new BizException("该充币通道已停用");
		}
		BigDecimal amount = AmountUtils.round2(param.getUsdtAmount());
		if (amount.compareTo(channel.getMinAmount()) < 0 || amount.compareTo(channel.getMaxAmount()) > 0) {
			throw new BizException("单笔限额为:" + channel.getMinAmount() + "-" + channel.getMaxAmount());
		}

		UsdtDepositAddress address = allocateAddress(channel.getId());
		BigDecimal actualExchangeRate = usdtDepositSettingRepo.findTopByOrderByLatelyUpdateTime().getExchangeRate();
		if (channel.getFloatRate() != null) {
			actualExchangeRate = actualExchangeRate.add(channel.getFloatRate());
		}
		BigDecimal grossPlatform = AmountUtils.multiply(amount, actualExchangeRate);
		BigDecimal fee = AmountUtils.percentOf(grossPlatform, channel.getFeeRate());
		BigDecimal platformAmount = AmountUtils.subtract(grossPlatform, fee);

		LocalDateTime now = LocalDateTime.now();
		UsdtDepositOrder order = new UsdtDepositOrder();
		order.setId(IdUtils.getId());
		order.setOrderNo(order.getId());
		order.setMemberId(member.getId());
		order.setChannelId(channel.getId());
		order.setAddressId(address.getId());
		order.setChainType(channel.getChainType());
		order.setDepositAddress(address.getAddress());
		order.setUsdtAmount(amount);
		order.setExchangeRate(actualExchangeRate);
		order.setFee(fee);
		order.setPlatformAmount(platformAmount);
		order.setStatus(Constant.USDT充币订单状态_待支付);
		order.setCreateTime(now);
		order.setExpireTime(now.plusMinutes(channel.getOrderExpireMinutes()));

		address.setStatus(Constant.USDT充币地址状态_占用中);
		address.setCurrentOrderId(order.getId());
		address.setLastUseTime(now);
		usdtDepositAddressRepo.save(address);
		usdtDepositOrderRepo.save(order);
		return order.getId();
	}

	@Lock(keys = "'usdtDepositSubmitTx' + #param.orderId")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void submitTxHash(@Valid SubmitUsdtDepositTxHashParam param) {
		UsdtDepositOrder order = usdtDepositOrderRepo.getOne(param.getOrderId());
		if (!param.getMemberId().equals(order.getMemberId())) {
			throw new BizException("无权操作");
		}
		expireIfNeeded(order);
		if (!Constant.USDT充币订单状态_待支付.equals(order.getStatus())) {
			throw new BizException("订单状态异常");
		}
		String txHash = param.getTxHash().trim();
		UsdtDepositOrder exists = usdtDepositOrderRepo.findTopByTxHash(txHash);
		if (exists != null && !exists.getId().equals(order.getId())) {
			throw new BizException("TxHash已被使用");
		}
		order.setTxHash(txHash);
		order.setStatus(Constant.USDT充币订单状态_确认中);
		usdtDepositOrderRepo.save(order);
	}

	@Lock(keys = "'usdtDepositConfirm' + #param.orderId")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void confirmCredited(@Valid ConfirmUsdtDepositOrderParam param) {
		UsdtDepositOrder order = usdtDepositOrderRepo.getOne(param.getOrderId());
		if (!(Constant.USDT充币订单状态_确认中.equals(order.getStatus()) || Constant.USDT充币订单状态_待支付.equals(order.getStatus()))) {
			throw new BizException("订单状态异常");
		}
		BigDecimal actualUsdt = param.getActualUsdt() != null ? AmountUtils.round2(param.getActualUsdt())
				: order.getUsdtAmount();
		order.setActualUsdt(actualUsdt);
		recalculatePlatformAmount(order, actualUsdt);
		creditMember(order);
		order.setStatus(Constant.USDT充币订单状态_已完成);
		order.setCreditTime(LocalDateTime.now());
		usdtDepositOrderRepo.save(order);
		releaseAddress(order.getAddressId(), order.getId(), actualUsdt);
		memberNotificationBiz.notifyUsdtDepositCredited(order);
	}

	@Lock(keys = "'usdtDepositClose' + #orderId")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void closeOrder(@NotBlank String orderId, String reason) {
		UsdtDepositOrder order = usdtDepositOrderRepo.getOne(orderId);
		if (Constant.USDT充币订单状态_已完成.equals(order.getStatus())) {
			throw new BizException("订单已完成");
		}
		order.setStatus(Constant.USDT充币订单状态_已关闭);
		order.setCloseReason(reason);
		usdtDepositOrderRepo.save(order);
		releaseAddress(order.getAddressId(), order.getId(), null);
	}

	private UsdtDepositAddress allocateAddress(String channelId) {
		Specification<UsdtDepositAddress> spec = (root, query, builder) -> builder.and(
				builder.equal(root.get("deletedFlag"), false), builder.equal(root.get("channelId"), channelId),
				builder.equal(root.get("status"), Constant.USDT充币地址状态_空闲));
		List<UsdtDepositAddress> addresses = usdtDepositAddressRepo.findAll(spec,
				Sort.by(Sort.Order.asc("lastUseTime"), Sort.Order.asc("createTime")));
		if (addresses.isEmpty()) {
			throw new BizException("暂无可用充币地址，请稍后再试");
		}
		return addresses.get(0);
	}

	private void recalculatePlatformAmount(UsdtDepositOrder order, BigDecimal actualUsdt) {
		UsdtDepositChannel channel = usdtDepositChannelRepo.getOne(order.getChannelId());
		BigDecimal actualExchangeRate = usdtDepositSettingRepo.findTopByOrderByLatelyUpdateTime().getExchangeRate();
		if (channel.getFloatRate() != null) {
			actualExchangeRate = actualExchangeRate.add(channel.getFloatRate());
		}
		BigDecimal grossPlatform = AmountUtils.multiply(actualUsdt, actualExchangeRate);
		BigDecimal feeRate = channel.getFeeRate() != null ? channel.getFeeRate() : BigDecimal.ZERO;
		BigDecimal fee = AmountUtils.percentOf(grossPlatform, feeRate);
		order.setFee(fee);
		order.setPlatformAmount(AmountUtils.subtract(grossPlatform, fee));
	}

	public void creditMember(UsdtDepositOrder order) {
		BigDecimal platformAmount = order.getPlatformAmount();
		if (platformAmount == null || platformAmount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BizException("到账平台币金额异常");
		}
		memberBalanceBiz.addSellBalance(order.getMemberId(), platformAmount);
		BigDecimal balanceBefore = memberBalanceBiz.addBalance(order.getMemberId(), platformAmount);
		memberBalanceChangeLogRepo.save(MemberBalanceChangeLog.buildWithUsdtDeposit(order.getMemberId(), balanceBefore,
				platformAmount, order.getOrderNo()));
	}

	public void releaseAddress(String addressId, String orderId, BigDecimal receivedUsdt) {
		if (StrUtil.isBlank(addressId)) {
			return;
		}
		UsdtDepositAddress address = usdtDepositAddressRepo.getOne(addressId);
		if (Constant.USDT充币地址状态_占用中.equals(address.getStatus()) && orderId.equals(address.getCurrentOrderId())) {
			address.setStatus(Constant.USDT充币地址状态_空闲);
			address.setCurrentOrderId(null);
		}
		if (receivedUsdt != null) {
			address.setTotalReceived(AmountUtils.add(address.getTotalReceived(), receivedUsdt));
		}
		usdtDepositAddressRepo.save(address);
	}

	private void expireIfNeeded(UsdtDepositOrder order) {
		doExpireOrder(order);
	}

	private void expirePendingOrders() {
		LocalDateTime now = LocalDateTime.now();
		List<UsdtDepositOrder> orders = usdtDepositOrderRepo.findByStatusInAndExpireTimeLessThan(
				Arrays.asList(Constant.USDT充币订单状态_待支付, Constant.USDT充币订单状态_确认中), now);
		for (UsdtDepositOrder order : orders) {
			doExpireOrder(order);
		}
	}

	private void doExpireOrder(UsdtDepositOrder order) {
		if (order == null) {
			return;
		}
		if (!Arrays.asList(Constant.USDT充币订单状态_待支付, Constant.USDT充币订单状态_确认中).contains(order.getStatus())) {
			return;
		}
		if (order.getExpireTime() == null || !LocalDateTime.now().isAfter(order.getExpireTime())) {
			return;
		}
		order.setStatus(Constant.USDT充币订单状态_已过期);
		usdtDepositOrderRepo.save(order);
		releaseAddress(order.getAddressId(), order.getId(), null);
	}

	private Map<String, UsdtDepositChannel> loadChannelMap(List<UsdtDepositOrder> orders) {
		if (orders == null || orders.isEmpty()) {
			return Collections.emptyMap();
		}
		List<String> channelIds = orders.stream().map(UsdtDepositOrder::getChannelId).filter(StrUtil::isNotBlank)
				.distinct().collect(Collectors.toList());
		if (channelIds.isEmpty()) {
			return Collections.emptyMap();
		}
		Map<String, UsdtDepositChannel> channelMap = new HashMap<>();
		for (UsdtDepositChannel channel : usdtDepositChannelRepo.findAllById(channelIds)) {
			channelMap.put(channel.getId(), channel);
		}
		return channelMap;
	}

	private void enrichOrderVo(UsdtDepositOrderVO vo, UsdtDepositOrder order,
			Map<String, UsdtDepositChannel> channelMap) {
		if (vo == null || order == null) {
			return;
		}
		vo.enrichChannel(channelMap.get(order.getChannelId()));
	}

}
