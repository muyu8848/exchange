package com.aicompute.compute.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.aicompute.compute.domain.ComputeHostOrder;

public interface ComputeHostOrderRepo
		extends JpaRepository<ComputeHostOrder, String>, JpaSpecificationExecutor<ComputeHostOrder> {

	List<ComputeHostOrder> findByMemberAccountIdAndDeletedFlagFalseOrderByCreateTimeDesc(String memberAccountId);

	List<ComputeHostOrder> findByStatusNotAndDeletedFlagFalse(String status);

	ComputeHostOrder findByApplicationIdAndDeletedFlagFalse(String applicationId);

}
