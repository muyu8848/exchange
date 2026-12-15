package com.aicompute.compute.param;

import java.time.LocalDateTime;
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
import com.aicompute.compute.domain.ComputeHostOrder;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台主机订单查询条件：按会员、订单号、来源、状态与创建时间区间筛选。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class ComputeHostOrderQueryCondParam extends PageParam {

	/** 会员账号 */
	private String memberAccountId;

	/** 会员 uid */
	private Long memberUid;

	/** 主机订单号 */
	private String orderNo;

	/** 订单来源：PLATFORM-平台购机 SELF-自有主机 */
	private String source;

	/** 订单状态：TO_RENT / RENTING / PAUSED / RETURNED */
	private String status;

	@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime timeStart;

	@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime timeEnd;

	public Specification<ComputeHostOrder> buildSpecification() {
		ComputeHostOrderQueryCondParam param = this;
		return new Specification<ComputeHostOrder>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Predicate toPredicate(Root<ComputeHostOrder> root, CriteriaQuery<?> query,
					CriteriaBuilder builder) {
				List<Predicate> predicates = new ArrayList<>();
				predicates.add(builder.equal(root.get("deletedFlag"), false));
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
				if (StrUtil.isNotBlank(param.getSource())) {
					predicates.add(builder.equal(root.get("source"), param.getSource()));
				}
				if (StrUtil.isNotBlank(param.getStatus())) {
					predicates.add(builder.equal(root.get("status"), param.getStatus()));
				}
				if (param.getTimeStart() != null) {
					predicates.add(builder.greaterThanOrEqualTo(root.get("createTime"), param.getTimeStart()));
				}
				if (param.getTimeEnd() != null) {
					predicates.add(builder.lessThanOrEqualTo(root.get("createTime"), param.getTimeEnd()));
				}
				return builder.and(predicates.toArray(new Predicate[0]));
			}
		};
	}

}
