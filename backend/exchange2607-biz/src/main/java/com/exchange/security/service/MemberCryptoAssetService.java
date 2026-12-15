package com.exchange.member.service;

import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.exchange.common.exception.BizException;
import com.exchange.common.utils.CryptoPriceUtils;
import com.exchange.common.vo.PageResult;
import com.exchange.constants.Constant;
import com.exchange.contract.domain.SecondContractOrder;
import com.exchange.contract.repo.SecondContractOrderRepo;
import com.exchange.crypto.domain.Crypto;
import com.exchange.log.domain.MemberAssetChangeLog;
import com.exchange.log.repo.MemberAssetChangeLogRepo;
import com.exchange.member.domain.MemberAsset;
import com.exchange.member.param.AddMemberAssetParam;
import com.exchange.member.param.AdjustMemberAssetAvailableBalanceParam;
import com.exchange.member.param.MemberAssetQueryCondParam;
import com.exchange.member.repo.MemberAssetRepo;
import com.exchange.member.vo.ExportMemberCryptoAssetDataVO;
import com.exchange.member.vo.MemberCryptoAssetVO;
import com.exchange.member.vo.MyAssetOverviewVO;
import com.exchange.member.vo.MyCryptoAssetVO;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;

@Service
public class MemberCryptoAssetService {

	@Autowired
	private MemberCryptoAssetAdjust memberCryptoAssetAdjust;

	@Autowired
	private MemberAssetRepo memberCryptoAssetRepo;

	@Autowired
	private MemberAssetChangeLogRepo memberBalanceChangeLogRepo;

	@Autowired
	private SecondContractOrderRepo secondContractOrderRepo;

	@Transactional(readOnly = true)
	public MyAssetOverviewVO findMyAssetOverview(String memberAccountId) {
		MyAssetOverviewVO vo = new MyAssetOverviewVO();
		vo.setAvailableAsset(findMyUsdtAsset(memberAccountId).getAvailableBalance());
		List<SecondContractOrder> inProgressOrders = secondContractOrderRepo
				.findByStateAndMemberAccountId(memberAccountId, memberAccountId);
		for (SecondContractOrder inProgressOrder : inProgressOrders) {
			vo.setLockAsset(NumberUtil.round(vo.getLockAsset() + inProgressOrder.getAmount(), 6).doubleValue());
		}
		vo.setPositionMargin(vo.getLockAsset());
		vo.setTotalAsset(NumberUtil.round(vo.getLockAsset() + vo.getAvailableAsset(), 6).doubleValue());
		Date now = new Date();
		List<SecondContractOrder> completedOrders = secondContractOrderRepo
				.findByMemberAccountIdAndCloseTimeGreaterThanEqualAndCloseTimeLessThanEqual(memberAccountId,
						DateUtil.beginOfDay(now).toJdkDate(), DateUtil.endOfDay(now).toJdkDate());
		for (SecondContractOrder completedOrder : completedOrders) {
			if (completedOrder.getPnl() == null) {
				continue;
			}
			vo.setTodayEarning(NumberUtil.round(vo.getTodayEarning() + completedOrder.getPnl(), 6).doubleValue());
		}
		return vo;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void addMemberAsset(AddMemberAssetParam param) {
		Double availableBalance = memberCryptoAssetRepo.findAvailableBalance(param.getMemberAccountId(),
				param.getCryptoCode());
		if (availableBalance != null) {
			throw new BizException("资产已存在");
		}
		memberCryptoAssetRepo.save(MemberAsset.build(param.getMemberAccountId(), param.getCryptoCode()));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void addAvailableBalance(AdjustMemberAssetAvailableBalanceParam param) {
		Double balanceBefore = memberCryptoAssetAdjust.addAvailableBalance(param.getMemberAccountId(),
				param.getCryptoCode(), param.getAmount());
		memberBalanceChangeLogRepo.save(MemberAssetChangeLog.buildWithSystem(param.getMemberAccountId(),
				param.getCryptoCode(), balanceBefore, param.getAmount(), param.getNote()));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void reduceAvailableBalance(AdjustMemberAssetAvailableBalanceParam param) {
		Double balanceBefore = memberCryptoAssetAdjust.reduceAvailableBalance(param.getMemberAccountId(),
				param.getCryptoCode(), param.getAmount());
		memberBalanceChangeLogRepo.save(MemberAssetChangeLog.buildWithSystem(param.getMemberAccountId(),
				param.getCryptoCode(), balanceBefore, -param.getAmount(), param.getNote()));
	}

	@Transactional(readOnly = true)
	public List<ExportMemberCryptoAssetDataVO> findExportMemberCryptoAssetData(MemberAssetQueryCondParam param) {
		List<MemberAsset> result = memberCryptoAssetRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime")));
		return ExportMemberCryptoAssetDataVO.convertFor(result);
	}

	@Transactional(readOnly = true)
	public Double findMyTotalAsset(String memberAccountId) {
		Double cryptoTotalAsset = 0d;
		MemberAssetQueryCondParam param = new MemberAssetQueryCondParam();
		param.setMemberAccountId(memberAccountId);
		List<MemberAsset> result = memberCryptoAssetRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime")));
		for (MemberAsset memberAsset : result) {
			Crypto crypto = memberAsset.getCrypto();
			if (crypto.getStablecoinFlag()) {
				cryptoTotalAsset += memberAsset.getAvailableBalance();
			} else {
				String closePrice = CryptoPriceUtils.getClosePrice(memberAsset.getCryptoCode());
				if (StrUtil.isNotBlank(closePrice)) {
					cryptoTotalAsset += (memberAsset.getAvailableBalance() * Double.parseDouble(closePrice));
				}
			}
		}
		return NumberUtil.round(cryptoTotalAsset, 2).doubleValue();
	}

	@Transactional(readOnly = true)
	public MyCryptoAssetVO findMyUsdtAsset(String memberAccountId) {
		MemberAssetQueryCondParam param = new MemberAssetQueryCondParam();
		param.setMemberAccountId(memberAccountId);
		param.setCryptoCode(Constant.USDT);
		MemberAsset result = memberCryptoAssetRepo.findOne(param.buildSpecification()).orElse(null);
		return MyCryptoAssetVO.convertFor(result);
	}

	@Transactional(readOnly = true)
	public PageResult<MemberCryptoAssetVO> findMemberAssetByPage(MemberAssetQueryCondParam param) {
		Page<MemberAsset> result = memberCryptoAssetRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("createTime"))));
		PageResult<MemberCryptoAssetVO> pageResult = new PageResult<>(
				MemberCryptoAssetVO.convertFor(result.getContent()), param.getPageNum(), param.getPageSize(),
				result.getTotalElements());
		return pageResult;
	}

}
