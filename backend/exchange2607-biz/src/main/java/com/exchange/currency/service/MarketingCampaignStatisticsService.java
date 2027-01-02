package com.tcmcms.marketing.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.tcmcms.constants.Constant;
import com.tcmcms.coupon.repo.MemberCouponRepo;
import com.tcmcms.dictconfig.DictHolder;
import com.tcmcms.marketing.domain.MarketingCampaign;
import com.tcmcms.marketing.domain.MarketingCampaignStoreScope;
import com.tcmcms.marketing.repo.MarketingCampaignRepo;
import com.tcmcms.marketing.repo.MarketingCampaignStoreScopeRepo;
import com.tcmcms.marketing.repo.MarketingReferralRecordRepo;
import com.tcmcms.marketing.vo.MarketingCampaignStatisticsVO;
import com.tcmcms.marketing.vo.StoreMarketingCampaignOverviewVO;

import cn.hutool.core.util.StrUtil;

@Service
public class MarketingCampaignStatisticsService {

	@Autowired
	private MarketingCampaignRepo marketingCampaignRepo;

	@Autowired
	private MarketingReferralRecordRepo marketingReferralRecordRepo;

	@Autowired
	private MemberCouponRepo memberCouponRepo;

	@Autowired
	private MarketingCampaignStoreScopeRepo marketingCampaignStoreScopeRepo;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public MarketingCampaignStatisticsVO getStatistics() {
		LocalDateTime now = LocalDateTime.now();
		MarketingCampaignStatisticsVO vo = new MarketingCampaignStatisticsVO();
		vo.setTotalCampaignCount(marketingCampaignRepo.countNotDeleted());
		vo.setActiveCampaignCount(
				marketingCampaignRepo.countActive(Constant.启用状态_启用, now));
		vo.setTotalViewCount(marketingCampaignRepo.sumViewCount());
		vo.setTotalJoinClickCount(marketingCampaignRepo.sumJoinClickCount());
		vo.setTotalReferralSuccessCount(
				marketingReferralRecordRepo.countByStatus(Constant.老带新记录状态_已奖励));
		vo.setTotalReferralFailCount(
				marketingReferralRecordRepo.countByStatus(Constant.老带新记录状态_失败));
		vo.setReferralConversionRate(calcRate(vo.getTotalReferralSuccessCount(),
				vo.getTotalReferralSuccessCount() + vo.getTotalReferralFailCount()));
		vo.setTypeStats(buildTypeStats());
		vo.setCampaignStats(buildCampaignStats());
		vo.setReferralDailyStats(buildReferralDailyStats());
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public StoreMarketingCampaignOverviewVO findStoreOverview(String storeId) {
		StoreMarketingCampaignOverviewVO vo = new StoreMarketingCampaignOverviewVO();
		List<MarketingCampaign> campaigns = marketingCampaignRepo.findApplicableToStore(storeId);
		LocalDateTime now = LocalDateTime.now();
		for (MarketingCampaign campaign : campaigns) {
			StoreMarketingCampaignOverviewVO.StoreCampaignStatVO item = new StoreMarketingCampaignOverviewVO.StoreCampaignStatVO();
			item.setId(campaign.getId());
			item.setTitle(campaign.getTitle());
			item.setCampaignType(campaign.getCampaignType());
			item.setCampaignTypeName(
					DictHolder.getDictItemName("marketingCampaignType", campaign.getCampaignType()));
			item.setStartTime(campaign.getStartTime());
			item.setEndTime(campaign.getEndTime());
			item.setViewCount(safeInt(campaign.getViewCount()));
			item.setJoinClickCount(safeInt(campaign.getJoinClickCount()));
			item.setReferralSuccessCount((int) marketingReferralRecordRepo.countByCampaignIdAndStatus(campaign.getId(),
					Constant.老带新记录状态_已奖励));
			item.setReferralFailCount((int) marketingReferralRecordRepo.countByCampaignIdAndStatus(campaign.getId(),
					Constant.老带新记录状态_失败));
			item.setClientVisibleLabel(resolveClientVisibleLabel(campaign, now));
			item.setAllStores(isAllStores(campaign.getId()));
			vo.getCampaigns().add(item);
		}
		return vo;
	}

	private List<MarketingCampaignStatisticsVO.CampaignTypeStatVO> buildTypeStats() {
		List<MarketingCampaignStatisticsVO.CampaignTypeStatVO> stats = new ArrayList<>();
		for (Object[] row : marketingCampaignRepo.countGroupByType()) {
			MarketingCampaignStatisticsVO.CampaignTypeStatVO item = new MarketingCampaignStatisticsVO.CampaignTypeStatVO();
			String campaignType = (String) row[0];
			item.setCampaignType(campaignType);
			item.setCampaignTypeName(DictHolder.getDictItemName("marketingCampaignType", campaignType));
			item.setCampaignCount(((Number) row[1]).longValue());
			item.setViewCount(((Number) row[2]).longValue());
			item.setJoinClickCount(((Number) row[3]).longValue());
			if (Constant.营销活动类型_老带新.equals(campaignType)) {
				item.setReferralSuccessCount(
						marketingReferralRecordRepo.countByStatus(Constant.老带新记录状态_已奖励));
			}
			stats.add(item);
		}
		stats.sort(Comparator.comparing(MarketingCampaignStatisticsVO.CampaignTypeStatVO::getCampaignType));
		return stats;
	}

	private List<MarketingCampaignStatisticsVO.CampaignItemStatVO> buildCampaignStats() {
		List<MarketingCampaign> campaigns = marketingCampaignRepo.findNotDeletedAll();
		List<MarketingCampaignStatisticsVO.CampaignItemStatVO> stats = new ArrayList<>();
		for (MarketingCampaign campaign : campaigns) {
			stats.add(buildCampaignItemStat(campaign));
		}
		return stats;
	}

	private MarketingCampaignStatisticsVO.CampaignItemStatVO buildCampaignItemStat(MarketingCampaign campaign) {
		MarketingCampaignStatisticsVO.CampaignItemStatVO item = new MarketingCampaignStatisticsVO.CampaignItemStatVO();
		item.setId(campaign.getId());
		item.setTitle(campaign.getTitle());
		item.setCampaignType(campaign.getCampaignType());
		item.setCampaignTypeName(DictHolder.getDictItemName("marketingCampaignType", campaign.getCampaignType()));
		item.setStartTime(campaign.getStartTime());
		item.setEndTime(campaign.getEndTime());
		long viewCount = safeInt(campaign.getViewCount());
		long joinClickCount = safeInt(campaign.getJoinClickCount());
		item.setViewCount(viewCount);
		item.setJoinClickCount(joinClickCount);
		item.setClickThroughRate(calcRate(joinClickCount, viewCount));
		long referralSuccess = marketingReferralRecordRepo.countByCampaignIdAndStatus(campaign.getId(),
				Constant.老带新记录状态_已奖励);
		long referralFail = marketingReferralRecordRepo.countByCampaignIdAndStatus(campaign.getId(),
				Constant.老带新记录状态_失败);
		item.setReferralSuccessCount(referralSuccess);
		item.setReferralFailCount(referralFail);
		item.setReferralConversionRate(calcRate(referralSuccess, referralSuccess + referralFail));
		if (Constant.营销活动类型_领券.equals(campaign.getCampaignType())
				&& StrUtil.isNotBlank(campaign.getCouponTemplateId())) {
			item.setCouponIssuedCount(memberCouponRepo.countByTemplateIdAndCreateTimeBetween(
					campaign.getCouponTemplateId(), campaign.getStartTime(), campaign.getEndTime()));
		}
		return item;
	}

	private List<MarketingCampaignStatisticsVO.ReferralDailyStatVO> buildReferralDailyStats() {
		LocalDateTime fromTime = LocalDate.now().minusDays(6).atStartOfDay();
		List<MarketingCampaignStatisticsVO.ReferralDailyStatVO> stats = new ArrayList<>();
		for (Object[] row : marketingReferralRecordRepo.countDailySince(fromTime, Constant.老带新记录状态_已奖励,
				Constant.老带新记录状态_失败)) {
			MarketingCampaignStatisticsVO.ReferralDailyStatVO item = new MarketingCampaignStatisticsVO.ReferralDailyStatVO();
			item.setStatDate(String.valueOf(row[0]));
			item.setSuccessCount(((Number) row[1]).longValue());
			item.setFailCount(((Number) row[2]).longValue());
			stats.add(item);
		}
		return stats;
	}

	private boolean isAllStores(String campaignId) {
		List<MarketingCampaignStoreScope> scopes = marketingCampaignStoreScopeRepo.findByCampaignId(campaignId);
		return scopes == null || scopes.isEmpty();
	}

	private String resolveClientVisibleLabel(MarketingCampaign campaign, LocalDateTime now) {
		if (Boolean.TRUE.equals(campaign.getDeletedFlag())) {
			return "已删除";
		}
		if (!Constant.启用状态_启用.equals(campaign.getStatus())) {
			return "已停用";
		}
		if (campaign.getEndTime() != null && campaign.getEndTime().isBefore(now)) {
			return "已结束";
		}
		if (campaign.getStartTime() != null && campaign.getStartTime().isAfter(now)) {
			return "未开始";
		}
		return "展示中";
	}

	private static int safeInt(Integer value) {
		return value == null ? 0 : value;
	}

	private static BigDecimal calcRate(long numerator, long denominator) {
		if (denominator <= 0) {
			return BigDecimal.ZERO;
		}
		return BigDecimal.valueOf(numerator).divide(BigDecimal.valueOf(denominator), 4, RoundingMode.HALF_UP);
	}

}
