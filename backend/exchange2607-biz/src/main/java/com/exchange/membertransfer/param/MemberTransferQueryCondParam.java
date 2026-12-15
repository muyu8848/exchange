package com.c2cpay.membertransfer.param;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;

import com.c2cpay.common.param.PageParam;
import com.c2cpay.membertransfer.domain.MemberTransferOrder;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class MemberTransferQueryCondParam extends PageParam {

	private String memberId;

	/** all / out / in */
	private String direction;

	private String orderNo;

	private String fromMemberKw;

	private String toMemberKw;

	@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime timeStart;

	@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime timeEnd;

	public Specification<MemberTransferOrder> buildSpecification() {
		MemberTransferQueryCondParam param = this;
		return new Specification<MemberTransferOrder>() {

			private static final long serialVersionUID = 1L;

			@Override
			public Predicate toPredicate(Root<MemberTransferOrder> root, CriteriaQuery<?> query,
					CriteriaBuilder builder) {
				List<Predicate> predicates = new ArrayList<>();
				if (StrUtil.isNotBlank(param.getOrderNo())) {
					predicates.add(builder.equal(root.get("orderNo"), param.getOrderNo()));
				}
				if (StrUtil.isNotBlank(param.getMemberId())) {
					if ("out".equals(param.getDirection())) {
						predicates.add(builder.equal(root.get("fromMemberId"), param.getMemberId()));
					} else if ("in".equals(param.getDirection())) {
						predicates.add(builder.equal(root.get("toMemberId"), param.getMemberId()));
					} else {
						Predicate from = builder.equal(root.get("fromMemberId"), param.getMemberId());
						Predicate to = builder.equal(root.get("toMemberId"), param.getMemberId());
						predicates.add(builder.or(from, to));
					}
				}
				if (StrUtil.isNotBlank(param.getFromMemberKw())) {
					predicates.add(builder.or(
							builder.equal(root.join("fromMember", JoinType.LEFT).get("userName"), param.getFromMemberKw()),
							builder.equal(root.join("fromMember", JoinType.LEFT).get("walletAddr"),
									param.getFromMemberKw())));
				}
				if (StrUtil.isNotBlank(param.getToMemberKw())) {
					predicates.add(builder.or(
							builder.equal(root.join("toMember", JoinType.LEFT).get("userName"), param.getToMemberKw()),
							builder.equal(root.join("toMember", JoinType.LEFT).get("walletAddr"), param.getToMemberKw())));
				}
				if (param.getTimeStart() != null) {
					predicates.add(builder.greaterThanOrEqualTo(root.get("createTime"), param.getTimeStart()));
				}
				if (param.getTimeEnd() != null) {
					predicates.add(builder.lessThanOrEqualTo(root.get("createTime"), param.getTimeEnd()));
				}
				return predicates.isEmpty() ? null : builder.and(predicates.toArray(new Predicate[0]));
			}
		};
	}

}
