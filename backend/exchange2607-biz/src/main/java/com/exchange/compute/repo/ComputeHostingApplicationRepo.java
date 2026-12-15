package com.aicompute.compute.repo;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.aicompute.compute.domain.ComputeHostingApplication;

public interface ComputeHostingApplicationRepo
		extends JpaRepository<ComputeHostingApplication, String>, JpaSpecificationExecutor<ComputeHostingApplication> {

	List<ComputeHostingApplication> findByMemberAccountIdOrderByCreateTimeDesc(String memberAccountId);

	long countByMemberAccountId(String memberAccountId);

	long countByStage(String stage);

	/** 统计待后台确认的退托申请：已托管且已提交退托申请 */
	long countByStageAndReturnApplyTimeIsNotNull(String stage);

	boolean existsByMemberAccountIdAndAliasIgnoreCaseAndStageNotIn(String memberAccountId, String alias,
			Collection<String> closedStages);

}
