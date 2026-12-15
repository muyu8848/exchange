package com.aicompute.compute.param;

import java.util.ArrayList;
import java.util.List;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;

import com.aicompute.common.param.PageParam;
import com.aicompute.compute.domain.ComputeHostingApplication;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台托管申请列表查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class HostingApplicationQueryCondParam extends PageParam {

	/** 关键词：设备名称、GPU、申请单号、会员账号 */
	private String keyword;

	/** 阶段：review / handover / listing / hosted / withdrawn / rejected / returned */
	private String stage;

	/** 指定会员 */
	private String memberAccountId;

	/** 指定会员UID */
	private Long memberUid;

	/** 仅看已提交退托申请的记录：true-只看待退托 false-只看未申请退托 */
	private Boolean pendingReturn;

	public Specification<ComputeHostingApplication> buildSpecification() {
		HostingApplicationQueryCondParam param = this;
		return new Specification<ComputeHostingApplication>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Predicate toPredicate(Root<ComputeHostingApplication> root, CriteriaQuery<?> query,
					CriteriaBuilder builder) {
				List<Predicate> predicates = new ArrayList<>();
				if (StrUtil.isNotBlank(param.getKeyword())) {
					String like = "%" + param.getKeyword().trim() + "%";
					predicates.add(builder.or(builder.like(root.get("alias"), like),
							builder.like(root.get("gpu"), like), builder.like(root.get("refNo"), like),
							builder.like(root.join("memberAccount", JoinType.LEFT).get("userName"), like)));
				}
				if (StrUtil.isNotBlank(param.getStage())) {
					predicates.add(builder.equal(root.get("stage"), param.getStage()));
				}
				if (StrUtil.isNotBlank(param.getMemberAccountId())) {
					predicates.add(builder.equal(root.get("memberAccountId"), param.getMemberAccountId()));
				}
				if (param.getMemberUid() != null) {
					predicates.add(
							builder.equal(root.join("memberAccount", JoinType.LEFT).get("uid"), param.getMemberUid()));
				}
				if (param.getPendingReturn() != null) {
					predicates.add(Boolean.TRUE.equals(param.getPendingReturn())
							? builder.isNotNull(root.get("returnApplyTime"))
							: builder.isNull(root.get("returnApplyTime")));
				}
				return predicates.isEmpty() ? null : builder.and(predicates.toArray(new Predicate[0]));
			}
		};
	}

}
