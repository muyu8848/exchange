package com.exchange.task;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.exchange.AlltickCryptoMarketMonitor;

@Component
public class AlltickSendHeartbeat {

	@Autowired
	private AlltickCryptoMarketMonitor alltickCryptoMarketMonitor;

	@Scheduled(fixedRate = 10000)
	public void execute() {
		alltickCryptoMarketMonitor.sendHeartbeat();
	}

}
