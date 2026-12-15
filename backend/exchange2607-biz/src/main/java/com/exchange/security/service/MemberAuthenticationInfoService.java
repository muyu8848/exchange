package com.exchange.member.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.exchange.common.exception.BizException;
import com.exchange.common.utils.LanguageLocalUtils;
import com.exchange.common.vo.PageResult;
import com.exchange.constants.Constant;
import com.exchange.member.domain.MemberAccount;
import com.exchange.member.domain.MemberAuthenticationInfo;
import com.exchange.member.param.MemberAuthenticationInfoQueryCondParam;
import com.exchange.member.param.SubmitAuthenticationInfoParam;
import com.exchange.member.repo.MemberAccountRepo;
import com.exchange.member.repo.MemberAuthenticationInfoRepo;
import com.exchange.member.vo.MemberAuthenticationInfoVO;
import com.exchange.member.vo.MyMemberAuthenticationInfoVO;
import com.zengtengpeng.annotation.Lock;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Validated
@Service
public class MemberAuthenticationInfoService {

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Autowired
	private MemberAuthenticationInfoRepo memberAuthenticationInfoRepo;

	@Transactional(readOnly = true)
	public Long findPendingAuthenticationCount() {
		return memberAuthenticationInfoRepo.countByState(Constant.会员认证状态_待审核);
	}

	@Transactional(readOnly = true)
	public PageResult<MemberAuthenticationInfoVO> findAuthenticationInfoByPage(
			MemberAuthenticationInfoQueryCondParam param) {
		Page<MemberAuthenticationInfo> result = memberAuthenticationInfoRepo.findAll(param.buildSpecification(),
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("createTime"))));
		PageResult<MemberAuthenticationInfoVO> pageResult = new PageResult<>(
				MemberAuthenticationInfoVO.convertFor(result.getContent()), param.getPageNum(), param.getPageSize(),
				result.getTotalElements());
		return pageResult;
	}

	@Transactional(readOnly = true)
	public MyMemberAuthenticationInfoVO findMyAuthenticationInfo(String accountId) {
		MemberAccount member = memberAccountRepo.getOne(accountId);
		return MyMemberAuthenticationInfoVO.convertFor(member.getMemberAuthenticationInfo());
	}

	@Lock(keys = "'authenticationPassed' + #id")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void authenticationPassed(String id) {
		MemberAuthenticationInfo memberAuthenticationInfo = memberAuthenticationInfoRepo.getOne(id);
		if (!Constant.会员认证状态_待审核.equals(memberAuthenticationInfo.getState())) {
			throw new BizException("状态异常");
		}

		memberAuthenticationInfo.authenticationPassed();
		memberAuthenticationInfoRepo.save(memberAuthenticationInfo);

		MemberAccount memberAccount = memberAccountRepo.getOne(memberAuthenticationInfo.getMemberAccountId());
		memberAccount.setAuthenticationLevel(Constant.会员认证等级_身份认证);
		memberAccount.setFullName(memberAuthenticationInfo.getLastName() + memberAuthenticationInfo.getFirstName());
		memberAccountRepo.save(memberAccount);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void authenticationFail(String id, String note) {
		MemberAuthenticationInfo memberAuthenticationInfo = memberAuthenticationInfoRepo.getOne(id);
		memberAuthenticationInfo.authenticationFail(note);
		memberAuthenticationInfoRepo.save(memberAuthenticationInfo);

		MemberAccount memberAccount = memberAuthenticationInfo.getMemberAccount();
		memberAccount.setMemberAuthenticationInfoId(null);
		memberAccountRepo.save(memberAccount);
	}

	@Lock(keys = "'backendSubmitAuthenticationInfo' + #param.memberAccountId")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void backendSubmitAuthenticationInfo(SubmitAuthenticationInfoParam param) {
		submitAuthenticationInfo(param);
	}

	@Lock(keys = "'submitAuthenticationInfo' + #param.memberAccountId")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void submitAuthenticationInfo(SubmitAuthenticationInfoParam param) {
		MemberAccount memberAccount = memberAccountRepo.getOne(param.getMemberAccountId());
		if (!Constant.会员认证等级_基础认证.equals(memberAccount.getAuthenticationLevel())) {
			throw new BizException(LanguageLocalUtils.message("account.idAuthCompleted"));
		}
		MemberAuthenticationInfo existAuthenticationInfo = memberAuthenticationInfoRepo
				.findTopByMemberAccountIdAndState(memberAccount.getId(), Constant.会员认证状态_待审核);
		if (existAuthenticationInfo != null) {
			throw new BizException(LanguageLocalUtils.message("common.resubmit"));
		}

		MemberAuthenticationInfo authenticationInfo = param.convertToPo();
		memberAuthenticationInfoRepo.save(authenticationInfo);

		memberAccount.setMemberAuthenticationInfoId(authenticationInfo.getId());
		memberAccountRepo.save(memberAccount);

		String accountType = memberAccount.getAccountType();
		if (Constant.会员账号类型_试玩账号.equals(accountType)) {
			authenticationPassed(authenticationInfo.getId());
		}
	}

}
