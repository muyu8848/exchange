package com.aicompute.compute.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.aicompute.compute.domain.ComputeMachineModel;

public interface ComputeMachineModelRepo
		extends JpaRepository<ComputeMachineModel, String>, JpaSpecificationExecutor<ComputeMachineModel> {

	Optional<ComputeMachineModel> findByIdAndDeletedFlagFalse(String id);

	List<ComputeMachineModel> findByDeletedFlagFalseOrderBySortNumAscIdAsc();

	boolean existsByModelCodeAndDeletedFlagFalse(String modelCode);

	boolean existsByModelCodeAndDeletedFlagFalseAndIdNot(String modelCode, String id);

}
