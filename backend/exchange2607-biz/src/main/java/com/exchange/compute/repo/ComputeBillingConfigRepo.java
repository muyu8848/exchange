package com.aicompute.compute.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aicompute.compute.domain.ComputeBillingConfig;

public interface ComputeBillingConfigRepo extends JpaRepository<ComputeBillingConfig, String> {

}
