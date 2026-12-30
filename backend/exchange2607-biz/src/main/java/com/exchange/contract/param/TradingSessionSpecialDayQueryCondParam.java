package com.exchange.contract.param;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;

import com.exchange.common.param.PageParam;
import com.exchange.contract.domain.TradingSessionSpecialDay;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class TradingSessionSpecialDayQueryCondParam extends PageParam {

	private String tradingSessionCode;

	/** 类型：CLOSED / EARLY_CLOSE / LATE_OPEN / CUSTOM */
	private String specialType;

	@DateTimeFormat(pattern = "yyyy-MM-dd")
	private LocalDate tradeDateStart;

	@DateTimeFormat(pattern = "yyyy-MM-dd")
	private LocalDate tradeDateEnd;

	public Specification<TradingSessionSpecialDay> buildSpecification() {
		TradingSessionSpecialDayQueryCondParam param = this;
		return (root, query, builder) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (StrUtil.isNotBlank(param.getTradingSessionCode())) {
				predicates.add(builder.equal(root.get("tradingSessionCode"), param.getTradingSessionCode()));
			}
			if (StrUtil.isNotBlank(param.getSpecialType())) {
				predicates.add(builder.equal(root.get("specialType"), param.getSpecialType()));
			}
			if (param.getTradeDateStart() != null) {
				predicates.add(builder.greaterThanOrEqualTo(root.get("tradeDate"), param.getTradeDateStart()));
			}
			if (param.getTradeDateEnd() != null) {
				predicates.add(builder.lessThanOrEqualTo(root.get("tradeDate"), param.getTradeDateEnd()));
			}
			return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(new Predicate[0]));
		};
	}

}
