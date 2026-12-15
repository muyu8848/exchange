package com.aicompute.compute.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aicompute.compute.domain.ComputeFavorite;

public interface ComputeFavoriteRepo extends JpaRepository<ComputeFavorite, String> {

	List<ComputeFavorite> findByMemberAccountIdOrderByCreateTimeDesc(String memberAccountId);

	ComputeFavorite findByMemberAccountIdAndModelId(String memberAccountId, String modelId);

	Integer deleteByMemberAccountIdAndModelId(String memberAccountId, String modelId);

}
