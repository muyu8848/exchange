package com.tcmcms.marketing.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.tcmcms.constants.Constant;
import com.tcmcms.coupon.domain.CouponTemplate;
import com.tcmcms.coupon.repo.CouponTemplateRepo;
import com.tcmcms.marketing.domain.MarketingCampaign;
import com.tcmcms.marketing.repo.MarketingCampaignRepo;
import com.tcmcms.marketing.repo.MarketingReferralRecordRepo;
import com.tcmcms.marketing.vo.ClientMarketingCampaignVO;
import com.tcmcms.marketing.vo.ClientReferralStatsVO;
import com.tcmcms.marketing.vo.MarketingCampaignVO;

import cn.hutool.core.util.StrUtil;

@Component
public class MarketingReferralSupport {

	@Autowired
	private MarketingCampaignRepo marketingCampaignRepo;

	@Autowired
	private MarketingReferralRecordRepo marketingReferralRecordRepo;

	@Autowired
	private CouponTemplateRepo couponTemplateRepo;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ClientReferralStatsVO findMyStats(String campaignId, String memberAccountId) {
		ClientReferralStatsVO vo = new ClientReferralStatsVO();
		MarketingCampaign campaign = marketingCampaignRepo.findById(campaignId).orElse(null);
		if (campaign != null) {
			vo.setMaxInvitePerMember(campaign.getMaxInvitePerMember());
		}
		int count = (int) marketingReferralRecordRepo.countByCampaignIdAndInviterMemberIdAndStatus(campaignId,
				memberAccountId, Constant.老带新记录状态_已奖励);
		vo.setInviteCount(count);
		return vo;
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public long countSuccessByCampaignId(String campaignId) {
		return marketingReferralRecordRepo.countByCampaignIdAndStatus(campaignId, Constant.老带新记录状态_已奖励);
	}

	public void fillReferralRewardDesc(ClientMarketingCampaignVO vo, MarketingCampaign po) {
		if (!Constant.营销活动类型_老带新.equals(po.getCampaignType())) {
			return;
		}
		vo.setInviterRewardDesc(buildRewardDesc(po.getInviterRewardType(), po.getInviterCouponTemplateId(),
				po.getInviterRewardBalance()));
		vo.setInviteeRewardDesc(buildRewardDesc(po.getInviteeRewardType(), po.getInviteeCouponTemplateId(),
				po.getInviteeRewardBalance()));
		vo.setMaxInvitePerMember(po.getMaxInvitePerMember());
	}

	public void fillAdminReferralFields(MarketingCampaignVO vo, MarketingCampaign po) {
		if (!Constant.营销活动类型_老带新.equals(po.getCampaignType())) {
			return;
		}
		vo.setInviterRewardTypeName(
				com.tcmcms.dictconfig.DictHolder.getDictItemName("referralRewardType", po.getInviterRewardType()));
		vo.setInviteeRewardTypeName(
				com.tcmcms.dictconfig.DictHolder.getDictItemName("referralRewardType", po.getInviteeRewardType()));
		if (StrUtil.isNotBlank(po.getInviterCouponTemplateId())) {
			couponTemplateRepo.findById(po.getInviterCouponTemplateId())
					.ifPresent(t -> vo.setInviterCouponTemplateName(t.getName()));
		}
		if (StrUtil.isNotBlank(po.getInviteeCouponTemplateId())) {
			couponTemplateRepo.findById(po.getInviteeCouponTemplateId())
					.ifPresent(t -> vo.setInviteeCouponTemplateName(t.getName()));
		}
		vo.setReferralSuccessCount((int) countSuccessByCampaignId(po.getId()));
	}

	private String buildRewardDesc(String rewardType, String couponTemplateId, BigDecimal balance) {
		if (Constant.老带新奖励类型_优惠券.equals(rewardType)) {
			if (StrUtil.isBlank(couponTemplateId)) {
				return "优惠券";
			}
			return couponTemplateRepo.findById(couponTemplateId).map(CouponTemplate::getName).orElse("优惠券");
		}
		if (Constant.老带新奖励类型_储值.equals(rewardType)) {
			if (balance == null || balance.compareTo(BigDecimal.ZERO) <= 0) {
				return "储值赠送";
			}
			return "储值 ¥" + balance.stripTrailingZeros().toPlainString();
		}
		return "—";
	}

}
