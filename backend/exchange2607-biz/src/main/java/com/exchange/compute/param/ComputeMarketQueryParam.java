package com.aicompute.compute.param;

import java.util.ArrayList;
import java.util.List;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;

import com.aicompute.compute.domain.ComputeMachineModel;
import com.aicompute.constants.Constant;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import lombok.Data;

/**
 * 客户端机型市场筛选参数（游客可传，仅 onlySaved 需要登录）。
 */
@Data
public class ComputeMarketQueryParam {

	/** 机型定位：all/null 表示不限 */
	private String type;

	/** 显卡数量 */
	private Integer cardCount;

	/** 关键词：匹配型号、GPU、编码 */
	private String keyword;

	/** 排序：default-默认 asc-租金升序 desc-租金降序 */
	private String sort;

	/** 仅看收藏（需登录） */
	private Boolean onlySaved;

	/** 服务端注入的当前会员，仅 onlySaved 使用 */
	private String memberAccountId;

	public Specification<ComputeMachineModel> buildSpecification(List<String> savedModelIds) {
		ComputeMarketQueryParam param = this;
		return new Specification<ComputeMachineModel>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Predicate toPredicate(Root<ComputeMachineModel> root, CriteriaQuery<?> query,
					CriteriaBuilder builder) {
				List<Predicate> predicates = new ArrayList<>();
				predicates.add(builder.equal(root.get("deletedFlag"), false));
				predicates.add(builder.equal(root.get("status"), Constant.启用状态_启用));
				if (StrUtil.isNotBlank(param.getType()) && !"all".equalsIgnoreCase(param.getType())) {
					predicates.add(builder.equal(root.get("modelType"), param.getType()));
				}
				if (param.getCardCount() != null) {
					predicates.add(builder.equal(root.get("cardCount"), param.getCardCount()));
				}
				if (StrUtil.isNotBlank(param.getKeyword())) {
					String like = "%" + param.getKeyword().trim() + "%";
					predicates.add(builder.or(builder.like(root.get("name"), like),
							builder.like(root.get("gpu"), like), builder.like(root.get("modelCode"), like)));
				}
				if (CollectionUtil.isNotEmpty(savedModelIds)) {
					predicates.add(root.get("id").in(savedModelIds));
				}
				return builder.and(predicates.toArray(new Predicate[0]));
			}
		};
	}

}
