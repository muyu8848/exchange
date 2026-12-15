package com.c2cpay.membertransfer.repo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.c2cpay.membertransfer.domain.MemberTransferOrder;

public interface MemberTransferOrderRepo
		extends JpaRepository<MemberTransferOrder, String>, JpaSpecificationExecutor<MemberTransferOrder> {

	long countByFromMemberIdAndCreateTimeGreaterThanEqualAndCreateTimeLessThan(String fromMemberId,
			LocalDateTime timeStart, LocalDateTime timeEnd);

	@Query("select coalesce(sum(o.amount + coalesce(o.fee, 0)), 0) from MemberTransferOrder o where o.fromMemberId = ?1 and o.createTime >= ?2 and o.createTime < ?3")
	BigDecimal sumOutDebitByFromMemberIdAndCreateTimeBetween(String fromMemberId, LocalDateTime timeStart,
			LocalDateTime timeEnd);

	@Modifying
	@Query(nativeQuery = true, value = "delete from member_transfer_order where create_time >= ?1 and create_time <= ?2")
	Integer dataClean(LocalDateTime startTime, LocalDateTime endTime);

}
