package com.aicompute.compute.param;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;

import com.aicompute.common.param.PageParam;
import com.aicompute.compute.domain.ComputeDailyBill;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台日结账单查询条件：按会员、订单号与账单日期区间筛选。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class ComputeDailyBillQueryCondParam extends PageParam {

	/** 会员账号 */
	private String memberAccountId;

	/** 会员 uid */
	private Long memberUid;

	/** 主机订单号 */
	private String orderNo;

	/** 账单日期起（含） */
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dayStart;

	/** 账单日期止（含） */
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dayEnd;

	public Specification<ComputeDailyBill> buildSpecification() {
		ComputeDailyBillQueryCondParam param = this;
		return new Specification<ComputeDailyBill>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Predicate toPredicate(Root<ComputeDailyBill> root, CriteriaQuery<?> query,
					CriteriaBuilder builder) {
				List<Predicate> predicates = new ArrayList<>();
				if (StrUtil.isNotBlank(param.getMemberAccountId())) {
					predicates.add(builder.equal(root.get("memberAccountId"), param.getMemberAccountId()));
				}
				if (param.getMemberUid() != null) {
					predicates.add(builder.equal(root.join("memberAccount", JoinType.LEFT).get("uid"),
							param.getMemberUid()));
				}
				if (StrUtil.isNotBlank(param.getOrderNo())) {
					predicates.add(builder.equal(root.get("orderNo"), param.getOrderNo().trim()));
				}
				if (param.getDayStart() != null) {
					predicates.add(builder.greaterThanOrEqualTo(root.get("billDay"), param.getDayStart()));
				}
				if (param.getDayEnd() != null) {
					predicates.add(builder.lessThanOrEqualTo(root.get("billDay"), param.getDayEnd()));
				}
				return predicates.isEmpty() ? null : builder.and(predicates.toArray(new Predicate[0]));
			}
		};
	}

}
