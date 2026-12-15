package com.aicompute.compute.repo;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.aicompute.compute.domain.ComputeDailyBill;

public interface ComputeDailyBillRepo
		extends JpaRepository<ComputeDailyBill, String>, JpaSpecificationExecutor<ComputeDailyBill> {

	boolean existsByOrderIdAndBillDay(String orderId, LocalDate billDay);

	List<ComputeDailyBill> findByMemberAccountIdOrderByBillDayDescCreateTimeDesc(String memberAccountId);

}
