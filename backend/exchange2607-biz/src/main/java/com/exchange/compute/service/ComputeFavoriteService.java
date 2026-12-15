package com.aicompute.compute.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import javax.validation.constraints.NotBlank;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.aicompute.common.exception.BizException;
import com.aicompute.common.utils.IdUtils;
import com.aicompute.compute.domain.ComputeFavorite;
import com.aicompute.compute.domain.ComputeMachineModel;
import com.aicompute.compute.repo.ComputeFavoriteRepo;
import com.aicompute.compute.repo.ComputeMachineModelRepo;
import com.aicompute.constants.Constant;

@Validated
@Service
public class ComputeFavoriteService {

	@Autowired
	private ComputeFavoriteRepo computeFavoriteRepo;

	@Autowired
	private ComputeMachineModelRepo computeMachineModelRepo;

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void add(@NotBlank String memberAccountId, @NotBlank String modelId) {
		ComputeMachineModel model = computeMachineModelRepo.findByIdAndDeletedFlagFalse(modelId).orElse(null);
		if (model == null || !Constant.启用状态_启用.equals(model.getStatus())) {
			throw new BizException("机型不存在或已下架");
		}
		if (computeFavoriteRepo.findByMemberAccountIdAndModelId(memberAccountId, modelId) != null) {
			return;
		}
		ComputeFavorite po = new ComputeFavorite();
		po.setId(IdUtils.getId());
		po.setMemberAccountId(memberAccountId);
		po.setModelId(modelId);
		po.setCreateTime(LocalDateTime.now());
		computeFavoriteRepo.save(po);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void remove(@NotBlank String memberAccountId, @NotBlank String modelId) {
		computeFavoriteRepo.deleteByMemberAccountIdAndModelId(memberAccountId, modelId);
	}

	@Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
	public List<String> findMyModelIds(@NotBlank String memberAccountId) {
		return computeFavoriteRepo.findByMemberAccountIdOrderByCreateTimeDesc(memberAccountId).stream()
				.map(ComputeFavorite::getModelId).collect(Collectors.toList());
	}

}
