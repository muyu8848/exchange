package com.exchange;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.exchange.constants.Constant;
import com.exchange.crypto.service.CryptoService;
import com.exchange.crypto.vo.CryptoVO;
import com.zengtengpeng.annotation.MQListener;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.OkHttpClient.Builder;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

@Slf4j
@Component
public class AlltickCryptoMarketMonitor implements CommandLineRunner {

	private Map<String, String> alltickCryptoMap = new HashMap<>();

	private WebSocket businessWebSocket;

	private Integer reconnectCount = 0;

	private Integer maxReconnectCount = 50000;

	@Value("${proxyHost}")
	private String proxyHost;

	@Value("${proxyPort}")
	private Integer proxyPort;
	
	@Value("${alltickToken}")
	private String alltickToken;

	@Autowired
	private StringRedisTemplate redisTemplate;

	@Autowired
	private CryptoService cryptoService;

	public void monitorCrypto() {
		List<CryptoVO> allCryptos = cryptoService.findAll();
		for (CryptoVO crypto : allCryptos) {
			if (crypto.getStablecoinFlag()) {
				continue;
			}
			if (StrUtil.isBlank(crypto.getAlltickCode())) {
				continue;
			}
			alltickCryptoMap.put(crypto.getAlltickCode(), crypto.getCryptoCode());
		}
		if (MapUtil.isEmpty(alltickCryptoMap)) {
			return;
		}
		Map<String, Object> data = new HashMap<>();
		data.put("cmd_id", 22004);
		data.put("seq_id", 100);
		data.put("trace", IdUtil.fastSimpleUUID());
		List<Map<String, String>> symbol_list = new ArrayList<>();
		for (String key : alltickCryptoMap.keySet()) {
			symbol_list.add(MapUtil.builder("code", key).build());
		}
		data.put("data", MapUtil.builder("symbol_list", symbol_list).build());
		String jsonStr = JSONUtil.toJsonStr(data);
		businessWebSocket.send(jsonStr);
	}

	public void sendHeartbeat() {
		Map<String, Object> data = new HashMap<>();
		data.put("cmd_id", 22000);
		data.put("seq_id", 100);
		data.put("trace", IdUtil.fastSimpleUUID());
		data.put("data", new HashMap<String, String>());
		String jsonStr = JSONUtil.toJsonStr(data);
		if (businessWebSocket != null) {
			businessWebSocket.send(jsonStr);
		}
	}

	public void syncDayKline() {
		Map<String, String> tmpAllickCryptoMap = new HashMap<>();
		List<CryptoVO> allCryptos = cryptoService.findAll();
		for (CryptoVO crypto : allCryptos) {
			if (crypto.getStablecoinFlag()) {
				continue;
			}
			if (StrUtil.isBlank(crypto.getAlltickCode())) {
				continue;
			}
			tmpAllickCryptoMap.put(crypto.getAlltickCode(), crypto.getCryptoCode());
		}
		if (MapUtil.isEmpty(tmpAllickCryptoMap)) {
			return;
		}
		Proxy proxy = null;
		if (StrUtil.isNotBlank(proxyHost)) {
			proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyHost, proxyPort));
		}
		Builder builder = new OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(15,
				TimeUnit.SECONDS);
		if (proxy != null) {
			builder.proxy(proxy);
		}
		OkHttpClient okHttpClient = builder.build();
		Map<String, Object> bodyMap = new HashMap<>();
		bodyMap.put("trace", IdUtil.fastSimpleUUID());
		List<Map<String, Object>> data_list = new ArrayList<>();
		for (String code : tmpAllickCryptoMap.keySet()) {
			Map<String, Object> data = new HashMap<>();
			data.put("code", code);
			data.put("kline_type", 8);
			data.put("kline_timestamp_end", 0);
			data.put("query_kline_num", 1);
			data.put("adjust_type", 0);
			data_list.add(data);
		}
		bodyMap.put("data", MapUtil.builder("data_list", data_list).build());
		RequestBody requestBody = RequestBody.create(MediaType.get("application/json; charset=utf-8"),
				JSONUtil.toJsonStr(bodyMap));
		Request request = new Request.Builder().post(requestBody)
				.url("https://quote.alltick.io/quote-b-api/batch-kline?token=" + alltickToken)
				.build();
		boolean exceptionFlag = false;
		String responseData = null;
		try {
			Response response = okHttpClient.newCall(request).execute();
			responseData = response.body().string();
		} catch (IOException e) {
			exceptionFlag = true;
			responseData = e.getMessage();
		}
		if (exceptionFlag) {
			log.error("批量日k线接口请求异常：" + responseData);
			return;
		}
		if (!JSONUtil.isTypeJSONObject(responseData)) {
			log.error("批量日k线接口返回非json：" + responseData);
			return;
		}
		JSONObject jsonObject = JSONUtil.parseObj(responseData);
		if (jsonObject.containsKey("error_msg")) {
			log.error("批量日k线接口返回报错：" + jsonObject.getStr("error_msg"));
			return;
		}
		if (jsonObject.getInt("ret") != 200) {
			log.error("批量日k线接口返回报错：" + responseData);
			return;
		}

		JSONArray jsonArray = jsonObject.getJSONObject("data").getJSONArray("kline_list");
		for (int j = 0; j < jsonArray.size(); j++) {
			JSONObject cryptoJsonObject = jsonArray.getJSONObject(j);
			String cryptoCode = cryptoJsonObject.getStr("code");
			cryptoCode = tmpAllickCryptoMap.get(cryptoCode);
			JSONObject klineDataJsonObject = cryptoJsonObject.getJSONArray("kline_data").getJSONObject(0);
			String openPrice = klineDataJsonObject.getStr("open_price");
			String closePrice = klineDataJsonObject.getStr("close_price");
			String highestPrice = klineDataJsonObject.getStr("high_price");
			String lowestPrice = klineDataJsonObject.getStr("low_price");

			redisTemplate.opsForValue().set(Constant.最高价 + cryptoCode, highestPrice, 60, TimeUnit.SECONDS);
			redisTemplate.opsForValue().set(Constant.最低价 + cryptoCode, lowestPrice, 60, TimeUnit.SECONDS);
			redisTemplate.opsForValue().set(Constant.开盘价 + cryptoCode, openPrice, 60, TimeUnit.SECONDS);
			redisTemplate.opsForValue().set(Constant.收盘价 + cryptoCode, closePrice, 60, TimeUnit.SECONDS);
		}
	}

	public void reconnect() {
		if (reconnectCount < maxReconnectCount) {
			try {
				TimeUnit.SECONDS.sleep(10);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			log.info("reconnect count: {}", reconnectCount);
			connect();
			reconnectCount++;
		} else {
			log.error("Reconnect over {} times, please check network", maxReconnectCount);
		}
	}

	public void connect() {
		alltickCryptoMap = new HashMap<>();
		if (businessWebSocket != null) {
			businessWebSocket.close(1000, null);
		}
		Proxy proxy = null;
		if (StrUtil.isNotBlank(proxyHost)) {
			proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyHost, proxyPort));
		}
		Builder builder = new OkHttpClient.Builder();
		if (proxy != null) {
			builder.proxy(proxy);
		}
		OkHttpClient okHttpClient = builder.build();
		Request request = new Request.Builder()
				.url("wss://quote.alltick.io/quote-b-ws-api?token=" + alltickToken).build();
		businessWebSocket = okHttpClient.newWebSocket(request, new WebSocketListener() {
			@Override
			public void onOpen(WebSocket webSocket, Response response) {
			}

			@Override
			public void onMessage(WebSocket webSocket, String text) {
				if (!text.startsWith("{\"cmd_id\":22998")) {
//					log.info(text);
					return;
				}
				JSONObject jsonObject = JSONUtil.parseObj(text);
				String cryptoCode = jsonObject.getByPath("data.code", String.class);
				cryptoCode = alltickCryptoMap.get(cryptoCode);
				String closePrice = jsonObject.getByPath("data.price", String.class);
				String timestamp = jsonObject.getByPath("data.tick_time", String.class);
				redisTemplate.opsForValue().set(Constant.收盘价 + cryptoCode, closePrice, 60, TimeUnit.SECONDS);
				redisTemplate.opsForValue().set(Constant.最后更新价格时间 + cryptoCode, timestamp, 60, TimeUnit.SECONDS);
			}

			@Override
			public void onFailure(WebSocket webSocket, Throwable t, Response response) {
				reconnect();
			}

			@Override
			public void onClosed(WebSocket webSocket, int code, String reason) {
				System.out.println("onClosed");
			}
		});
		monitorCrypto();
	}

	@Override
	public void run(String... args) throws Exception {
		connect();
	}

	@MQListener(name = Constant.监控实时价格)
	public void monitorRealTimePrice(String topicName, String value) {
		System.out.println("monitorRealTimePrice");
		this.reconnectCount = 0;
		connect();
	}

}
