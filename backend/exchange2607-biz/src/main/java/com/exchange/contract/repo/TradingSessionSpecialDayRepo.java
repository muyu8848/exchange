package com.exchange.contract.repo;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.exchange.contract.domain.TradingSessionSpecialDay;

public interface TradingSessionSpecialDayRepo
		extends JpaRepository<TradingSessionSpecialDay, String>, JpaSpecificationExecutor<TradingSessionSpecialDay> {

	TradingSessionSpecialDay findTopByTradingSessionCodeAndTradeDate(String tradingSessionCode, LocalDate tradeDate);

}
