package com.exchange.contract.service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.redisson.api.RDelayedQueue;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.exchange.common.exception.BizException;
import com.exchange.common.utils.CryptoPriceUtils;
import com.exchange.common.utils.LanguageLocalUtils;
import com.exchange.common.vo.PageResult;
import com.exchange.constants.Constant;
import com.exchange.contract.domain.SecondContractCrypto;
import com.exchange.contract.domain.SecondContractOrder;
import com.exchange.contract.domain.SecondContractPeriodConfig;
import com.exchange.contract.param.SecondContractOpenPositionParam;
import com.exchange.contract.param.SecondContractOrderQueryCondParam;
import com.exchange.contract.repo.SecondContractCryptoRepo;
import com.exchange.contract.repo.SecondContractOrderRepo;
import com.exchange.contract.repo.SecondContractPeriodConfigRepo;
import com.exchange.contract.vo.MySecondContractOrderVO;
import com.exchange.contract.vo.SecondContractOrderSubtotalVO;
import com.exchange.contract.vo.SecondContractOrderVO;
import com.exchange.log.domain.MemberAssetChangeLog;
import com.exchange.log.repo.MemberAssetChangeLogRepo;
import com.exchange.member.domain.MemberAccount;
import com.exchange.member.repo.MemberAccountRepo;
import com.exchange.member.service.MemberCryptoAssetAdjust;
import com.exchange.setting.repo.SecondContractSettingRepo;
import com.zengtengpeng.annotation.Lock;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class SecondContractOrderService {

	@Autowired
	private RedissonClient redissonClient;

	@Autowired
	private MemberCryptoAssetAdjust memberCryptoAssetAdjust;

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Autowired
	private SecondContractCryptoRepo secondContractCryptoRepo;

	@Autowired
	private SecondContractPeriodConfigRepo secondContractPeriodConfigRepo;

	@Autowired
	private SecondContractOrderRepo secondContractOrderRepo;

	@Autowired
	private MemberAssetChangeLogRepo memberCryptoAssetChangeLogRepo;

	@Autowired
	private SecondContractSettingRepo secondContractSettingRepo;

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void ctrlWinLose(String orderId, String ctrlWinLose) {
		SecondContractOrder order = secondContractOrderRepo.findById(orderId).orElse(null);
		if (order == null) {
			return;
		}
		if (!Constant.秒合约订单状态_进行中.equals(order.getState())) {
			throw new BizException("该订单已完结");
		}

		order.setCtrlWinLose(ctrlWinLose);
		secondContractOrderRepo.save(order);
	}

	@Transactional(readOnly = true)
	public MySecondContractOrderVO findMySecondContractOrderById(String id) {
		return MySecondContractOrderVO.convertFor(secondContractOrderRepo.getOne(id));
	}

	@Transactional(readOnly = true)
	public PageResult<MySecondContractOrderVO> findMySecondContractOrderByPage(
			SecondContractOrderQueryCondParam param) {
		Page<SecondContractOrder> result = secondContractOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("openTime"))));
		PageResult<MySecondContractOrderVO> pageResult = new PageResult<>(
				MySecondContractOrderVO.convertFor(result.getContent()), param.getPageNum(), param.getPageSize(),
				result.getTotalElements());
		return pageResult;
	}

	@Transactional(readOnly = true)
	public SecondContractOrderSubtotalVO secondContractOrderSubtotal(SecondContractOrderQueryCondParam param) {
		SecondContractOrderSubtotalVO vo = new SecondContractOrderSubtotalVO();
		List<SecondContractOrder> records = secondContractOrderRepo.findAll(param.buildSpecification());
		for (SecondContractOrder record : records) {
			if (Constant.秒合约订单状态_已完成.equals(record.getState())) {
				vo.setAmount(NumberUtil.round(vo.getAmount() + record.getAmount(), 4).doubleValue());
				vo.setPnl(NumberUtil.round(vo.getPnl() + record.getPnl(), 4).doubleValue());
				vo.setCommission(NumberUtil.round(vo.getCommission() + record.getCommission(), 4).doubleValue());
				vo.setCount(vo.getCount() + 1);
			}
		}
		return vo;
	}

	@Transactional(readOnly = true)
	public PageResult<SecondContractOrderVO> findSecondContractOrderByPage(SecondContractOrderQueryCondParam param) {
		Page<SecondContractOrder> result = secondContractOrderRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("openTime"))));
		PageResult<SecondContractOrderVO> pageResult = new PageResult<>(
				SecondContractOrderVO.convertFor(result.getContent()), param.getPageNum(), param.getPageSize(),
				result.getTotalElements());
		return pageResult;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void closePosition() {
		List<SecondContractOrder> orders = secondContractOrderRepo
				.findByStateAndExpectCloseTimeLessThan(Constant.秒合约订单状态_进行中, new Date());
		for (SecondContractOrder order : orders) {
			redissonClient.getTopic(Constant.秒合约平仓).publish(order.getId());
		}
	}

	@Lock(keys = "'closePosition' + #id")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void closePosition(String id) {
		SecondContractOrder order = secondContractOrderRepo.findById(id).orElse(null);
		if (order == null) {
			return;
		}
		if (!Constant.秒合约订单状态_进行中.equals(order.getState())) {
			return;
		}
		// 未到平仓时间
		if (order.getExpectCloseTime().getTime() - new Date().getTime() > 1000) {
			log.warn("未到平仓时间");
			return;
		}
		SecondContractCrypto secondContractCrypto = secondContractCryptoRepo
				.findTopByCryptoCodeAndDeletedFlagFalse(order.getCryptoCode());
		String closePriceStr = CryptoPriceUtils.getClosePrice(secondContractCrypto.getCryptoCode());
		if (StrUtil.isBlank(closePriceStr)) {
			log.warn("未同步最新币价");
			return;
		}

		double closePrice = Double.parseDouble(closePriceStr);
		Double openPrice = order.getOpenPrice();
		int compareResult = Double.compare(closePrice, openPrice);
		String ctrlWinLose = order.getCtrlWinLose();
		if (StrUtil.isBlank(ctrlWinLose) || Constant.秒合约输赢_正常.equals(ctrlWinLose)
				|| Constant.秒合约输赢_随机.equals(ctrlWinLose)) {
			if (compareResult == 0) {
				order.setPnl(0d);
			} else {
				if ((Constant.合约方向_多.equals(order.getDirection()) && compareResult > 0)
						|| (Constant.合约方向_空.equals(order.getDirection()) && compareResult < 0)) {
					double pnl = NumberUtil.round(order.getAmount() * order.getOdds(), 4).doubleValue();
					order.setPnl(pnl);
				} else {
					order.setPnl(-order.getAmount());
				}
			}
		} else if (Constant.秒合约输赢_必赢.equals(ctrlWinLose)) {
			if (!((Constant.合约方向_多.equals(order.getDirection()) && compareResult > 0)
					|| (Constant.合约方向_空.equals(order.getDirection()) && compareResult < 0))) {
				int scale = new BigDecimal(Double.toString(secondContractCrypto.getPriceMinUnit())).scale();
				if (Constant.合约方向_多.equals(order.getDirection())) {
					closePrice = NumberUtil
							.round(openPrice + (secondContractCrypto.getPriceMinUnit() * RandomUtil.randomInt(1, 10)),
									scale)
							.doubleValue();
				} else {
					closePrice = NumberUtil
							.round(openPrice - (secondContractCrypto.getPriceMinUnit() * RandomUtil.randomInt(1, 10)),
									scale)
							.doubleValue();
				}
			}
			double pnl = NumberUtil.round(order.getAmount() * order.getOdds(), 4).doubleValue();
			order.setPnl(pnl);
		} else {
			if ((Constant.合约方向_多.equals(order.getDirection()) && compareResult > 0)
					|| (Constant.合约方向_空.equals(order.getDirection()) && compareResult < 0)) {
				int scale = new BigDecimal(Double.toString(secondContractCrypto.getPriceMinUnit())).scale();
				if (Constant.合约方向_多.equals(order.getDirection())) {
					closePrice = NumberUtil
							.round(openPrice - (secondContractCrypto.getPriceMinUnit() * RandomUtil.randomInt(1, 10)),
									scale)
							.doubleValue();
				} else {
					closePrice = NumberUtil
							.round(openPrice + (secondContractCrypto.getPriceMinUnit() * RandomUtil.randomInt(1, 10)),
									scale)
							.doubleValue();
				}
			}
			order.setPnl(-order.getAmount());
		}

		order.setClosePrice(closePrice);
		order.setCloseTime(new Date());
		order.setState(Constant.秒合约订单状态_已完成);
		if (order.getPnl() > 0) {
			Double commissionPercent = secondContractSettingRepo.findTopByOrderByLatelyUpdateTime()
					.getCommissionPercent();
			order.setCommission(NumberUtil.round(order.getAmount() * commissionPercent * 0.01, 4).doubleValue());
		}
		secondContractOrderRepo.save(order);
		if (order.getPnl() >= 0) {
			Double balanceBefore = memberCryptoAssetAdjust.addAvailableBalance(order.getMemberAccountId(),
					Constant.USDT, order.getAmount() + order.getPnl() - order.getCommission());
			memberCryptoAssetChangeLogRepo.save(MemberAssetChangeLog
					.buildWithSecondContractClosePosition(order.getMemberAccountId(), balanceBefore, order));
		}
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public String openPosition(SecondContractOpenPositionParam param) {
		MemberAccount memberAccount = memberAccountRepo.getOne(param.getMemberAccountId());
		memberAccount.validBasicRisk();
		SecondContractCrypto secondContractCrypto = secondContractCryptoRepo
				.findTopByCryptoCodeAndDeletedFlagFalse(param.getCryptoCode());
		if (secondContractCrypto == null) {
			throw new BizException(LanguageLocalUtils.message("common.unknownCrypto"));
		}
		if (!Constant.启用状态_启用.equals(secondContractCrypto.getState())) {
			throw new BizException(LanguageLocalUtils.message("common.unavailableCrypto"));
		}
		String lastUpdatePriceTime = CryptoPriceUtils.getLastUpdatePriceTime(secondContractCrypto.getCryptoCode());
		if (StrUtil.isBlank(lastUpdatePriceTime)) {
			throw new BizException(LanguageLocalUtils.message("common.notSyncLatestPrice"));
		}
		String currentPrice = CryptoPriceUtils.getClosePrice(secondContractCrypto.getCryptoCode());
		if (StrUtil.isBlank(currentPrice)) {
			throw new BizException(LanguageLocalUtils.message("common.notSyncLatestPrice"));
		}
		if (!(Constant.合约方向_多.equals(param.getDirection()) || Constant.合约方向_空.equals(param.getDirection()))) {
			throw new BizException(LanguageLocalUtils.message("contract.unknownDirection"));
		}
		SecondContractPeriodConfig periodConfig = secondContractPeriodConfigRepo
				.findTopByCryptoCodeAndPeriod(param.getCryptoCode(), param.getPeriod());
		if (periodConfig == null) {
			throw new BizException(LanguageLocalUtils.message("contract.unknownPeriod"));
		}
		if (param.getAmount() < periodConfig.getMinAmount()) {
			throw new BizException(
					LanguageLocalUtils.message("contract.minimumOpenPositionAmount", periodConfig.getMinAmount()));
		}
		if (param.getAmount() > periodConfig.getMaxAmount()) {
			throw new BizException(
					LanguageLocalUtils.message("contract.maximumOpenPositionAmount", periodConfig.getMaxAmount()));
		}

		Double balanceBefore = memberCryptoAssetAdjust.reduceAvailableBalance(param.getMemberAccountId(), Constant.USDT,
				param.getAmount());
		SecondContractOrder order = param.convertToPo(
				Double.parseDouble(CryptoPriceUtils.getClosePrice(secondContractCrypto.getCryptoCode())),
				periodConfig.getOdds());
		order.setCtrlWinLose(memberAccount.getSecondContractWinLose());
		secondContractOrderRepo.save(order);
		memberCryptoAssetChangeLogRepo.save(MemberAssetChangeLog
				.buildWithSecondContractOpenPosition(param.getMemberAccountId(), balanceBefore, order));

		RDelayedQueue<String> queue = redissonClient.getDelayedQueue(redissonClient.getBlockingDeque(Constant.秒合约队列));
		queue.offer(order.getId(), order.getPeriod(), TimeUnit.SECONDS);
		return order.getId();
	}

}
