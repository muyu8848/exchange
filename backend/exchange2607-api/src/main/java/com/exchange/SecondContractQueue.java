package com.exchange;

import org.redisson.api.RQueue;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.exchange.constants.Constant;

import cn.hutool.core.util.StrUtil;

@Component
public class SecondContractQueue implements CommandLineRunner {

	@Autowired
	private RedissonClient redissonClient;

	@Override
	public void run(String... args) throws Exception {
		RQueue<String> queue = redissonClient.getBlockingDeque(Constant.秒合约队列);
		while (true) {
			String message = queue.poll();
			if (StrUtil.isNotBlank(message)) {
				redissonClient.getTopic(Constant.秒合约平仓).publish(message);
			}
		}
	}

}
