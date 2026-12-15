package com.c2cpay.payout.param;

import java.util.ArrayList;
import java.util.Arrays;
import java.time.LocalDateTime;
import java.util.List;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;

import com.c2cpay.common.param.PageParam;
import com.c2cpay.payout.domain.PayoutOrder;
import com.c2cpay.merchant.support.MerchantAgentBindSpecs;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class PayoutOrderQueryCondParam extends PageParam {

	private String orderNo;

	private String merchantOrderNo;

	private String merchantId;

	private String merchantUserName;

	private String memberInfoKw;

	private String merchantKw;

	private String status;

	private String playerAccount;

	@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime timeStart;

	@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime timeEnd;

	private String merchantAgentId;

	public Specification<PayoutOrder> buildSpecification() {
		PayoutOrderQueryCondParam param = this;
		Specification<PayoutOrder> spec = new Specification<PayoutOrder>() {
			/**
			 * 
			 */
			private static final long serialVersionUID = 1L;

			public Predicate toPredicate(Root<PayoutOrder> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
				List<Predicate> predicates = new ArrayList<Predicate>();
				if (StrUtil.isNotBlank(param.getOrderNo())) {
					predicates.add(builder.equal(root.get("orderNo"), param.getOrderNo()));
				}
				if (StrUtil.isNotBlank(param.getMerchantOrderNo())) {
					predicates.add(builder.equal(root.get("merchantOrderNo"), param.getMerchantOrderNo()));
				}
				if (StrUtil.isNotBlank(param.getMerchantId())) {
					predicates.add(builder.equal(root.get("merchantId"), param.getMerchantId()));
				}
				if (StrUtil.isNotBlank(param.getMerchantUserName())) {
					predicates.add(builder.equal(root.join("merchant", JoinType.INNER).get("userName"),
							param.getMerchantUserName()));
				}
				if (StrUtil.isNotBlank(param.getMemberInfoKw())) {
					Predicate or = builder.or(
							builder.equal(root.join("member", JoinType.INNER).get("userName"), param.getMemberInfoKw()),
							builder.equal(root.join("member", JoinType.INNER).get("walletAddr"),
									param.getMemberInfoKw()));
					Predicate and = builder.and(or);
					predicates.add(and);
				}
				if (StrUtil.isNotBlank(param.getMerchantKw())) {
					Predicate or = builder.or(
							builder.equal(root.join("merchant", JoinType.INNER).get("userName"), param.getMerchantKw()),
							builder.equal(root.join("merchant", JoinType.INNER).get("merchantName"),
									param.getMerchantKw()));
					Predicate and = builder.and(or);
					predicates.add(and);
				}
				if (StrUtil.isNotBlank(param.getStatus())) {
					predicates.add(root.get("status").in(Arrays.asList(param.getStatus().split(","))));
				}
				if (StrUtil.isNotBlank(param.getPlayerAccount())) {
					predicates.add(builder.equal(root.get("playerAccount"), param.getPlayerAccount()));
				}
				if (param.getTimeStart() != null) {
					predicates.add(
							builder.greaterThanOrEqualTo(root.get("createTime"), param.getTimeStart()));
				}
				if (param.getTimeEnd() != null) {
					predicates
							.add(builder.lessThanOrEqualTo(root.get("createTime"), param.getTimeEnd()));
				}
				if (StrUtil.isNotBlank(param.getMerchantAgentId())) {
					MerchantAgentBindSpecs.addMerchantBoundToAgentPredicate(predicates, builder, query,
							root.get("merchantId"), param.getMerchantAgentId());
				}
				return predicates.size() > 0 ? builder.and(predicates.toArray(new Predicate[predicates.size()])) : null;
			}
		};
		return spec;
	}

}
