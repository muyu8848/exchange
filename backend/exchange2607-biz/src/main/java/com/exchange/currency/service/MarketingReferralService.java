package com.tcmcms.marketing.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.tcmcms.marketing.domain.MarketingReferralRecord;
import com.tcmcms.marketing.param.ReferralRecordQueryCondParam;
import com.tcmcms.marketing.repo.MarketingReferralRecordRepo;
import com.tcmcms.marketing.vo.MarketingReferralRecordVO;
import com.tcmcms.member.domain.MemberAccount;
import com.tcmcms.member.repo.MemberAccountRepo;

import cn.hutool.core.util.StrUtil;

@Service
public class MarketingReferralService {

	@Autowired
	private MarketingReferralRecordRepo marketingReferralRecordRepo;

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<MarketingReferralRecordVO> findRecords(ReferralRecordQueryCondParam param) {
		List<MarketingReferralRecord> records = marketingReferralRecordRepo.findAll(param.buildSpecification(),
				Sort.by(Sort.Order.desc("createTime")));
		List<MarketingReferralRecordVO> vos = MarketingReferralRecordVO.convertFor(records);
		enrichRecordPhones(vos);
		return vos;
	}

	private void enrichRecordPhones(List<MarketingReferralRecordVO> vos) {
		List<String> memberIds = vos.stream().flatMap(vo -> java.util.stream.Stream.of(vo.getInviterMemberId(),
				vo.getInviteeMemberId())).filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
		Map<String, String> phoneMap = new HashMap<>();
		if (!memberIds.isEmpty()) {
			for (MemberAccount member : memberAccountRepo.findAllById(memberIds)) {
				phoneMap.put(member.getId(), maskPhone(member.getPhoneNumber()));
			}
		}
		for (MarketingReferralRecordVO vo : vos) {
			vo.setInviterPhone(phoneMap.get(vo.getInviterMemberId()));
			vo.setInviteePhone(phoneMap.get(vo.getInviteeMemberId()));
		}
	}

	private String maskPhone(String phone) {
		if (StrUtil.isBlank(phone) || phone.length() < 7) {
			return phone;
		}
		return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
	}

}
