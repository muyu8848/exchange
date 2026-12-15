package com.exchange.task;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.exchange.contract.service.SecondContractOrderService;

@Component
public class SecondContractClosePosition {
	
	@Autowired
	private SecondContractOrderService secondContractOrderService;

	@Scheduled(fixedRate = 5000)
	public void execute() {
		secondContractOrderService.closePosition();
	}

}
