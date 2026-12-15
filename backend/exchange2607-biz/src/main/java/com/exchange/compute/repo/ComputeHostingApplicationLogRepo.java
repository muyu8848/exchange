package com.aicompute.compute.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aicompute.compute.domain.ComputeHostingApplicationLog;

public interface ComputeHostingApplicationLogRepo extends JpaRepository<ComputeHostingApplicationLog, String> {

	List<ComputeHostingApplicationLog> findByApplicationIdOrderByCreateTimeAsc(String applicationId);

}
