package com.tcmcms.marketing.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.tcmcms.common.exception.BizException;
import com.tcmcms.common.vo.PageResult;
import com.tcmcms.constants.Constant;
import com.tcmcms.coupon.repo.CouponTemplateRepo;
import com.tcmcms.item.domain.ServicePackage;
import com.tcmcms.item.repo.ServicePackageRepo;
import com.tcmcms.marketing.domain.MarketingCampaign;
import com.tcmcms.marketing.domain.MarketingCampaignStoreScope;
import com.tcmcms.marketing.param.AddOrUpdateMarketingCampaignParam;
import com.tcmcms.marketing.param.MarketingCampaignQueryCondParam;
import com.tcmcms.marketing.repo.MarketingCampaignRepo;
import com.tcmcms.marketing.repo.MarketingCampaignStoreScopeRepo;
import com.tcmcms.marketing.vo.ClientMarketingCampaignVO;
import com.tcmcms.marketing.vo.MarketingCampaignVO;
import com.tcmcms.marketing.service.MarketingReferralSupport;
import com.tcmcms.store.domain.Store;
import com.tcmcms.store.repo.StoreRepo;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;

@Validated
@Service
public class MarketingCampaignService {

	@Autowired
	private MarketingCampaignRepo marketingCampaignRepo;

	@Autowired
	private MarketingCampaignStoreScopeRepo marketingCampaignStoreScopeRepo;

	@Autowired
	private CouponTemplateRepo couponTemplateRepo;

	@Autowired
	private ServicePackageRepo servicePackageRepo;

	@Autowired
	private StoreRepo storeRepo;

	@Autowired
	private MarketingReferralSupport marketingReferralSupport;

	@Autowired
	private MarketingCampaignNotifyBiz marketingCampaignNotifyBiz;

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public PageResult<MarketingCampaignVO> findByPage(MarketingCampaignQueryCondParam param) {
		Page<MarketingCampaign> result = marketingCampaignRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(),
						Sort.by(Sort.Order.asc("sortNum"), Sort.Order.desc("createTime"))));
		List<MarketingCampaignVO> vos = enrichAdminVos(MarketingCampaignVO.convertFor(result.getContent()));
		return new PageResult<>(vos, param.getPageNum(), param.getPageSize(), result.getTotalElements());
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public MarketingCampaignVO findById(String id) {
		MarketingCampaign po = marketingCampaignRepo.findById(id).orElse(null);
		if (po == null || Boolean.TRUE.equals(po.getDeletedFlag())) {
			return null;
		}
		MarketingCampaignVO vo = MarketingCampaignVO.convertFor(po);
		enrichAdminVo(vo);
		vo.setStoreIds(marketingCampaignStoreScopeRepo.findByCampaignId(id).stream()
				.map(MarketingCampaignStoreScope::getStoreId).collect(Collectors.toList()));
		return vo;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void addOrUpdate(AddOrUpdateMarketingCampaignParam param) {
		validateParam(param);
		MarketingCampaign po;
		if (StrUtil.isBlank(param.getId())) {
			po = param.convertToPo();
			marketingCampaignRepo.save(po);
		} else {
			po = marketingCampaignRepo.findById(param.getId()).orElseThrow(() -> new BizException("活动不存在"));
			BeanUtils.copyProperties(param, po);
			po.setUpdateTime(LocalDateTime.now());
			marketingCampaignRepo.save(po);
		}
		saveStoreScopes(po.getId(), param.getStoreIds());
		marketingCampaignNotifyBiz.tryPublishCatchUpStartReminder(po.getId());
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void del(String id) {
		MarketingCampaign po = marketingCampaignRepo.findById(id).orElseThrow(() -> new BizException("活动不存在"));
		po.deleted();
		marketingCampaignRepo.save(po);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<ClientMarketingCampaignVO> findActiveList() {
		LocalDateTime now = LocalDateTime.now();
		List<MarketingCampaign> list = marketingCampaignRepo
				.findByDeletedFlagFalseAndStatusAndEndTimeGreaterThanEqualOrderBySortNumAsc(Constant.启用状态_启用, now);
		return enrichClientVos(ClientMarketingCampaignVO.convertFor(list));
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public ClientMarketingCampaignVO findBanner() {
		List<ClientMarketingCampaignVO> list = findActiveList();
		return list.isEmpty() ? null : list.get(0);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ClientMarketingCampaignVO findClientById(String id, boolean recordView, String memberAccountId) {
		MarketingCampaign po = marketingCampaignRepo.findById(id).orElse(null);
		if (po == null || Boolean.TRUE.equals(po.getDeletedFlag())) {
			return null;
		}
		if (!isViewable(po)) {
			return null;
		}
		if (recordView) {
			po.recordView();
			marketingCampaignRepo.save(po);
		}
		ClientMarketingCampaignVO vo = ClientMarketingCampaignVO.convertFor(po);
		enrichClientVo(vo, po);
		enrichClientStoreScope(vo, po.getId());
		if (StrUtil.isNotBlank(memberAccountId)
				&& Constant.营销活动类型_老带新.equals(po.getCampaignType())) {
			vo.setMyInviteCount(
					marketingReferralSupport.findMyStats(id, memberAccountId).getInviteCount());
		}
		return vo;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void recordJoinClick(String id) {
		MarketingCampaign po = marketingCampaignRepo.findById(id).orElse(null);
		if (po == null || Boolean.TRUE.equals(po.getDeletedFlag())) {
			return;
		}
		po.recordJoinClick();
		marketingCampaignRepo.save(po);
	}

	private void validateParam(AddOrUpdateMarketingCampaignParam param) {
		normalizeCampaignTime(param);
		if (param.getStartTime().isAfter(param.getEndTime())) {
			throw new BizException("开始时间不能晚于结束时间");
		}
		if (Constant.营销活动类型_领券.equals(param.getCampaignType())) {
			clearReferralFields(param);
			if (StrUtil.isBlank(param.getCouponTemplateId())) {
				throw new BizException("领券活动需选择优惠券模板");
			}
			couponTemplateRepo.findById(param.getCouponTemplateId())
					.orElseThrow(() -> new BizException("优惠券模板不存在"));
		} else if (Constant.营销活动类型_套餐.equals(param.getCampaignType())) {
			clearReferralFields(param);
			if (StrUtil.isBlank(param.getServicePackageId())) {
				throw new BizException("套餐促销需选择套餐");
			}
			servicePackageRepo.findById(param.getServicePackageId())
					.orElseThrow(() -> new BizException("套餐不存在"));
		} else if (Constant.营销活动类型_品牌.equals(param.getCampaignType())) {
			param.setCouponTemplateId(null);
			param.setServicePackageId(null);
			clearReferralFields(param);
		} else if (Constant.营销活动类型_老带新.equals(param.getCampaignType())) {
			param.setCouponTemplateId(null);
			param.setServicePackageId(null);
			validateReferralParam(param);
		} else {
			throw new BizException("不支持的活动类型");
		}
	}

	private void normalizeCampaignTime(AddOrUpdateMarketingCampaignParam param) {
		if (param.getStartTime() != null) {
			param.setStartTime(param.getStartTime().toLocalDate().atStartOfDay());
		}
		if (param.getEndTime() != null) {
			param.setEndTime(param.getEndTime().toLocalDate().atTime(LocalTime.of(23, 59, 59)));
		}
	}

	private void validateReferralParam(AddOrUpdateMarketingCampaignParam param) {
		if (!hasValidReward(param.getInviteeRewardType(), param.getInviteeCouponTemplateId(),
				param.getInviteeRewardBalance())) {
			throw new BizException("请配置新客奖励");
		}
		if (StrUtil.isNotBlank(param.getInviterRewardType())
				&& !hasValidReward(param.getInviterRewardType(), param.getInviterCouponTemplateId(),
						param.getInviterRewardBalance())) {
			throw new BizException("邀请人奖励配置不完整");
		}
		if (param.getMaxInvitePerMember() != null && param.getMaxInvitePerMember() < 0) {
			throw new BizException("邀请上限不能为负数");
		}
		validateReferralRewardConfig("邀请人", param.getInviterRewardType(), param.getInviterCouponTemplateId(),
				param.getInviterRewardBalance());
		validateReferralRewardConfig("新客", param.getInviteeRewardType(), param.getInviteeCouponTemplateId(),
				param.getInviteeRewardBalance());
	}

	private void validateReferralRewardConfig(String role, String rewardType, String couponTemplateId,
			java.math.BigDecimal balance) {
		if (StrUtil.isBlank(rewardType)) {
			return;
		}
		if (Constant.老带新奖励类型_优惠券.equals(rewardType)) {
			if (StrUtil.isBlank(couponTemplateId)) {
				throw new BizException(role + "奖励需选择优惠券模板");
			}
			couponTemplateRepo.findById(couponTemplateId).orElseThrow(() -> new BizException("优惠券模板不存在"));
		} else if (Constant.老带新奖励类型_储值.equals(rewardType)) {
			if (balance == null || balance.compareTo(java.math.BigDecimal.ZERO) <= 0) {
				throw new BizException(role + "储值奖励金额需大于0");
			}
		} else {
			throw new BizException(role + "奖励类型不正确");
		}
	}

	private boolean hasValidReward(String rewardType, String couponTemplateId, java.math.BigDecimal balance) {
		if (StrUtil.isBlank(rewardType)) {
			return false;
		}
		if (Constant.老带新奖励类型_优惠券.equals(rewardType)) {
			return StrUtil.isNotBlank(couponTemplateId);
		}
		if (Constant.老带新奖励类型_储值.equals(rewardType)) {
			return balance != null && balance.compareTo(java.math.BigDecimal.ZERO) > 0;
		}
		return false;
	}

	private void clearReferralFields(AddOrUpdateMarketingCampaignParam param) {
		param.setInviterRewardType(null);
		param.setInviterCouponTemplateId(null);
		param.setInviterRewardBalance(null);
		param.setInviteeRewardType(null);
		param.setInviteeCouponTemplateId(null);
		param.setInviteeRewardBalance(null);
		param.setMaxInvitePerMember(null);
	}

	private void saveStoreScopes(String campaignId, List<String> storeIds) {
		marketingCampaignStoreScopeRepo.deleteByCampaignId(campaignId);
		if (CollectionUtil.isEmpty(storeIds)) {
			return;
		}
		List<MarketingCampaignStoreScope> scopes = new ArrayList<>();
		for (String storeId : storeIds) {
			scopes.add(MarketingCampaignStoreScope.create(campaignId, storeId));
		}
		marketingCampaignStoreScopeRepo.saveAll(scopes);
	}

	private boolean isViewable(MarketingCampaign po) {
		if (Boolean.TRUE.equals(po.getDeletedFlag())) {
			return false;
		}
		if (!Constant.启用状态_启用.equals(po.getStatus())) {
			return false;
		}
		LocalDateTime now = LocalDateTime.now();
		return po.getEndTime() != null && !po.getEndTime().isBefore(now);
	}

	private boolean isActive(MarketingCampaign po) {
		if (!isViewable(po)) {
			return false;
		}
		LocalDateTime now = LocalDateTime.now();
		return po.getStartTime() != null && !po.getStartTime().isAfter(now);
	}

	private List<MarketingCampaignVO> enrichAdminVos(List<MarketingCampaignVO> vos) {
		for (MarketingCampaignVO vo : vos) {
			enrichAdminVo(vo);
		}
		return vos;
	}

	private void enrichAdminVo(MarketingCampaignVO vo) {
		if (StrUtil.isNotBlank(vo.getCouponTemplateId())) {
			couponTemplateRepo.findById(vo.getCouponTemplateId())
					.ifPresent(t -> vo.setCouponTemplateName(t.getName()));
		}
		if (StrUtil.isNotBlank(vo.getServicePackageId())) {
			servicePackageRepo.findById(vo.getServicePackageId())
					.ifPresent(p -> vo.setServicePackageName(p.getPackageName()));
		}
		MarketingCampaign po = marketingCampaignRepo.findById(vo.getId()).orElse(null);
		if (po != null) {
			marketingReferralSupport.fillAdminReferralFields(vo, po);
		}
		if (CollectionUtil.isNotEmpty(vo.getStoreIds())) {
			Map<String, String> storeNameMap = loadStoreNameMap(vo.getStoreIds());
			vo.setStoreNames(vo.getStoreIds().stream().map(storeNameMap::get).filter(StrUtil::isNotBlank)
					.collect(Collectors.toList()));
		}
	}

	private List<ClientMarketingCampaignVO> enrichClientVos(List<ClientMarketingCampaignVO> vos) {
		for (ClientMarketingCampaignVO vo : vos) {
			MarketingCampaign po = marketingCampaignRepo.findById(vo.getId()).orElse(null);
			if (po != null) {
				enrichClientVo(vo, po);
			}
		}
		return vos;
	}

	private void enrichClientVo(ClientMarketingCampaignVO vo, MarketingCampaign po) {
		if (StrUtil.isNotBlank(po.getCouponTemplateId())) {
			couponTemplateRepo.findById(po.getCouponTemplateId())
					.ifPresent(t -> vo.setCouponTemplateName(t.getName()));
		}
		if (StrUtil.isNotBlank(po.getServicePackageId())) {
			servicePackageRepo.findById(po.getServicePackageId())
					.ifPresent(p -> vo.setServicePackageName(p.getPackageName()));
		}
		LocalDateTime now = LocalDateTime.now();
		vo.setStarted(po.getStartTime() != null && !po.getStartTime().isAfter(now));
		marketingReferralSupport.fillReferralRewardDesc(vo, po);
	}

	private void enrichClientStoreScope(ClientMarketingCampaignVO vo, String campaignId) {
		List<String> storeIds = marketingCampaignStoreScopeRepo.findByCampaignId(campaignId).stream()
				.map(MarketingCampaignStoreScope::getStoreId).collect(Collectors.toList());
		if (CollectionUtil.isEmpty(storeIds)) {
			vo.setAllStores(true);
			vo.setStoreNames(new ArrayList<>());
			return;
		}
		Map<String, String> storeNameMap = loadStoreNameMap(storeIds);
		vo.setAllStores(false);
		vo.setStoreNames(storeIds.stream().map(storeNameMap::get).filter(StrUtil::isNotBlank)
				.collect(Collectors.toList()));
	}

	private Map<String, String> loadStoreNameMap(List<String> storeIds) {
		Map<String, String> map = new HashMap<>();
		if (CollectionUtil.isEmpty(storeIds)) {
			return map;
		}
		List<Store> stores = storeRepo.findAllById(storeIds);
		for (Store store : stores) {
			map.put(store.getId(), store.getStoreName());
		}
		return map;
	}

}
