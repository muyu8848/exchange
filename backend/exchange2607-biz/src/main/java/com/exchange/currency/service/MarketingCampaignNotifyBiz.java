package com.tcmcms.marketing.service;

import java.time.LocalDateTime;
import java.util.List;

import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.tcmcms.constants.Constant;
import com.tcmcms.marketing.domain.MarketingCampaign;
import com.tcmcms.marketing.repo.MarketingCampaignRepo;
import com.tcmcms.member.repo.MemberAccountRepo;
import com.tcmcms.member.service.MemberMessageNotifier;

import com.zengtengpeng.annotation.Lock;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;

@Component
public class MarketingCampaignNotifyBiz {

	@Autowired
	private MarketingCampaignRepo marketingCampaignRepo;

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Autowired
	private MemberMessageNotifier memberMessageNotifier;

	@Autowired
	private RedissonClient redissonClient;

	@Lock(keys = "'marketingCampaignReminder'")
	public int sendReminders() {
		int count = 0;
		count += sendStartReminders();
		count += sendEndingReminders();
		return count;
	}

	/**
	 * 保存活动后：已在期内且启用、尚未发过开始提醒时，投递异步补发任务。
	 */
	public void tryPublishCatchUpStartReminder(String campaignId) {
		if (StrUtil.isBlank(campaignId)) {
			return;
		}
		MarketingCampaign campaign = marketingCampaignRepo.findById(campaignId).orElse(null);
		if (!isCatchUpStartReminderDue(campaign)) {
			return;
		}
		redissonClient.getTopic(Constant.营销活动开始提醒).publish(campaignId);
	}

	/**
	 * 消费 MQ：对单场活动补发「活动已开始」站内消息（按会员幂等）。
	 */
	public int sendStartReminderForCampaign(String campaignId) {
		if (StrUtil.isBlank(campaignId)) {
			return 0;
		}
		MarketingCampaign campaign = marketingCampaignRepo.findById(campaignId).orElse(null);
		if (!isCatchUpStartReminderDue(campaign)) {
			return 0;
		}
		return dispatchStartReminder(campaign);
	}

	private int sendStartReminders() {
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime windowStart = now.minusMinutes(1);
		List<MarketingCampaign> campaigns = marketingCampaignRepo.findStartingBetween(Constant.启用状态_启用,
				windowStart, now.plusSeconds(1));
		if (CollUtil.isEmpty(campaigns)) {
			return 0;
		}
		int count = 0;
		for (MarketingCampaign campaign : campaigns) {
			count += dispatchStartReminder(campaign);
		}
		return count;
	}

	private int sendEndingReminders() {
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime center = now.plusHours(24);
		LocalDateTime windowStart = center.minusMinutes(1);
		LocalDateTime windowEnd = center.plusMinutes(1);
		List<MarketingCampaign> campaigns = marketingCampaignRepo.findEndingBetween(Constant.启用状态_启用, windowStart,
				windowEnd);
		if (CollUtil.isEmpty(campaigns)) {
			return 0;
		}
		List<String> memberIds = memberAccountRepo.findIdByDeletedFlagFalse();
		int count = 0;
		for (MarketingCampaign campaign : campaigns) {
			for (String memberId : memberIds) {
				if (memberMessageNotifier.notifyCampaignEndingSoon(campaign, memberId)) {
					count++;
				}
			}
		}
		return count;
	}

	private int dispatchStartReminder(MarketingCampaign campaign) {
		List<String> memberIds = memberAccountRepo.findIdByDeletedFlagFalse();
		int count = 0;
		for (String memberId : memberIds) {
			if (memberMessageNotifier.notifyCampaignStarted(campaign, memberId)) {
				count++;
			}
		}
		return count;
	}

	private boolean isCatchUpStartReminderDue(MarketingCampaign campaign) {
		if (campaign == null || Boolean.TRUE.equals(campaign.getDeletedFlag())) {
			return false;
		}
		if (!Constant.启用状态_启用.equals(campaign.getStatus())) {
			return false;
		}
		LocalDateTime now = LocalDateTime.now();
		if (campaign.getStartTime() == null || campaign.getStartTime().isAfter(now)) {
			return false;
		}
		if (campaign.getEndTime() == null || campaign.getEndTime().isBefore(now)) {
			return false;
		}
		return !memberMessageNotifier.hasCampaignStartNotified(campaign.getId());
	}

}
