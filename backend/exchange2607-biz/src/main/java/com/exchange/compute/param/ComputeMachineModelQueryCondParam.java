package com.aicompute.compute.param;

import java.util.ArrayList;
import java.util.List;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;

import com.aicompute.common.param.PageParam;
import com.aicompute.compute.domain.ComputeMachineModel;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台机型列表查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class ComputeMachineModelQueryCondParam extends PageParam {

	/** 关键词：匹配型号、GPU、编码 */
	private String keyword;

	/** 机型定位：inference / versatile / training */
	private String type;

	/** 上架状态：1-上架 0-下架 */
	private String status;

	public Specification<ComputeMachineModel> buildSpecification() {
		ComputeMachineModelQueryCondParam param = this;
		return new Specification<ComputeMachineModel>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Predicate toPredicate(Root<ComputeMachineModel> root, CriteriaQuery<?> query,
					CriteriaBuilder builder) {
				List<Predicate> predicates = new ArrayList<>();
				predicates.add(builder.equal(root.get("deletedFlag"), false));
				if (StrUtil.isNotBlank(param.getKeyword())) {
					String like = "%" + param.getKeyword().trim() + "%";
					predicates.add(builder.or(builder.like(root.get("name"), like),
							builder.like(root.get("gpu"), like), builder.like(root.get("modelCode"), like)));
				}
				if (StrUtil.isNotBlank(param.getType())) {
					predicates.add(builder.equal(root.get("modelType"), param.getType()));
				}
				if (StrUtil.isNotBlank(param.getStatus())) {
					predicates.add(builder.equal(root.get("status"), param.getStatus().trim()));
				}
				return builder.and(predicates.toArray(new Predicate[0]));
			}
		};
	}

}
