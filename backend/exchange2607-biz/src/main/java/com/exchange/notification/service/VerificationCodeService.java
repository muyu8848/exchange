package com.exchange.verificationcode.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Properties;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.validation.Valid;

import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.validation.annotation.Validated;

import com.exchange.common.exception.BizException;
import com.exchange.common.utils.LanguageLocalUtils;
import com.exchange.common.utils.ThreadPoolUtils;
import com.exchange.common.vo.PageResult;
import com.exchange.constants.Constant;
import com.exchange.member.domain.MemberAccount;
import com.exchange.member.repo.MemberAccountRepo;
import com.exchange.setting.domain.MailSetting;
import com.exchange.setting.repo.MailSettingRepo;
import com.exchange.verificationcode.domain.VerificationCodeSendRecord;
import com.exchange.verificationcode.param.SendForgetLoginPwdVerificationCodeParam;
import com.exchange.verificationcode.param.SendRegisterVerificationCodeParam;
import com.exchange.verificationcode.param.VerificationCodeSendRecordQueryCondParam;
import com.exchange.verificationcode.repo.VerificationCodeSendRecordRepo;
import com.exchange.verificationcode.vo.VerificationCodeSendRecordVO;
import com.zengtengpeng.annotation.Lock;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Validator;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestAlgorithm;
import cn.hutool.crypto.digest.Digester;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Validated
@Service
public class VerificationCodeService {

	@Autowired
	private RedissonClient redissonClient;

	@Autowired
	private StringRedisTemplate redisTemplate;

	public static String 发送成功 = "sendSuccess";

	@Autowired
	private VerificationCodeSendRecordRepo sendRecordRepo;

	@Autowired
	private MailSettingRepo mailSettingRepo;

	@Autowired
	private MemberAccountRepo memberAccountRepo;

	@Lock(keys = "'sendForgetLoginPwdVerificationCode' + #userName")
	@Transactional
	public void sendForgetLoginPwdVerificationCode(SendForgetLoginPwdVerificationCodeParam param) {
		String userName = param.getUserName();
		MemberAccount memberAccount = memberAccountRepo.findByUserNameAndDeletedFlagIsFalse(userName);
		if (memberAccount == null) {
			throw new BizException(LanguageLocalUtils.message("account.accountNotExist"));
		}
		createVerificationCodeRecord(memberAccount.getAccountSource(), memberAccount.getPhoneAreaCode(),
				memberAccount.getUserName(), Constant.验证码类型_忘记密码);
	}

	@Lock(keys = "'sendRegisterVerificationCode' + #param.userName")
	@Transactional
	public void sendRegisterVerificationCode(SendRegisterVerificationCodeParam param) {
		String userName = param.getUserName();
		if (Constant.来源_手机号码.equals(param.getAccountSource())) {
			userName = param.getPhoneAreaCode() + userName;
		} else {
			if (!Validator.isEmail(param.getUserName())) {
				throw new BizException(LanguageLocalUtils.message("account.emailInvalid"));
			}
		}
		MemberAccount existAccount = memberAccountRepo.findByUserNameAndDeletedFlagIsFalse(userName);
		if (existAccount != null) {
			throw new BizException(LanguageLocalUtils.message("account.accountAlreadyRegistered"));
		}
		createVerificationCodeRecord(param.getAccountSource(), param.getPhoneAreaCode(), param.getUserName(),
				Constant.验证码类型_注册);
	}

	@Transactional
	public void createVerificationCodeRecord(String accountSource, String phoneAreaCode, String account,
			String verificationCodeType) {
		if (Constant.来源_手机号码.equals(accountSource)) {
			if (account.length() < 6 || account.length() > 12) {
				throw new BizException(LanguageLocalUtils.message("verificationCode.invalidPhoneNumber"));
			}
		}
		String smsCodeGet = redisTemplate.opsForValue().get(Constant.验证码发送限制 + account);
		if (StrUtil.isNotBlank(smsCodeGet)) {
			throw new BizException(LanguageLocalUtils.message("verificationCode.frequentGet"));
		}

		redisTemplate.opsForValue().set(Constant.验证码发送限制 + account, "1", 60, TimeUnit.SECONDS);
		String verificationCode = RandomUtil.randomNumbers(6);
//		verificationCode = "666666";
		redisTemplate.opsForValue().set(Constant.验证码 + account, verificationCode, 60 * 10, TimeUnit.SECONDS);

		VerificationCodeSendRecord verificationCodeSendRecord = VerificationCodeSendRecord.build(accountSource,
				phoneAreaCode, account, verificationCodeType, verificationCode);
		sendRecordRepo.save(verificationCodeSendRecord);

		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

			@Override
			public void afterCommit() {
				redissonClient.getTopic(Constant.发送验证码).publish(verificationCodeSendRecord.getId());
			}
		});
	}

	@Transactional(readOnly = true)
	public PageResult<VerificationCodeSendRecordVO> findSendRecordByPage(
			@Valid VerificationCodeSendRecordQueryCondParam param) {
		Specification<VerificationCodeSendRecord> spec = param.buildSpecification();
		Page<VerificationCodeSendRecord> result = sendRecordRepo.findAll(spec,
				PageRequest.of(param.getPageNum() - 1, param.getPageSize(), Sort.by(Sort.Order.desc("createTime"))));
		PageResult<VerificationCodeSendRecordVO> pageResult = new PageResult<>(
				VerificationCodeSendRecordVO.convertFor(result.getContent()), param.getPageNum(), param.getPageSize(),
				result.getTotalElements());
		return pageResult;
	}

	@Lock(keys = "'sendVerificationCode' + #id")
	@Transactional
	public void sendVerificationCode(String id) {
		VerificationCodeSendRecord sendRecord = sendRecordRepo.getOne(id);
		if (!Constant.验证码发送状态_未发送.equals(sendRecord.getState())) {
			return;
		}

		String result = "";
		if (Constant.来源_邮箱.equals(sendRecord.getAccountSource())) {
			result = sendEmail(sendRecord);
		} else {
			result = sendSms2(sendRecord);
		}
		if (发送成功.equals(result)) {
			sendRecord.success();
		} else {
			sendRecord.fail(result);
		}
		sendRecordRepo.save(sendRecord);
	}

	public String sendEmail(VerificationCodeSendRecord sendRecord) {
		MailSetting mailSetting = mailSettingRepo.findTopByOrderByLatelyUpdateTime();
		if (mailSetting.getHost().contains("gmail")) {
			return sendGmail(mailSetting, sendRecord);
		} else {
			MailAccount account = new MailAccount();
			account.setHost(mailSetting.getHost());
			account.setPort(mailSetting.getPort());
			account.setAuth(mailSetting.getNeedAuthFlag());
			account.setFrom(mailSetting.getMailAccount());
			account.setUser(mailSetting.getMailUser());
			account.setPass(mailSetting.getMailPwd());
			account.setStarttlsEnable(true);

			String responseStr = "";
			boolean exceptionFlag = false;
			try {
				MailUtil.send(account, CollUtil.newArrayList(sendRecord.getAccount()), "Verification Code",
						"Your verification code is: " + sendRecord.getVerificationCode()
								+ ", please enter within 10 minutes",
						false);
			} catch (Exception e) {
				exceptionFlag = true;
				responseStr = e.getMessage();
				log.error("邮件验证码接口接口请求失败");
			}
			if (exceptionFlag) {
				return responseStr;
			}
			return 发送成功;
		}

	}

	public String sendGmail(MailSetting mailSetting, VerificationCodeSendRecord sendRecord) {
		Properties properties = System.getProperties();
		properties.put("mail.smtp.host", mailSetting.getHost());
		properties.put("mail.smtp.port", mailSetting.getPort());
		properties.put("mail.smtp.auth", "true");
		properties.put("mail.smtp.starttls.enable", "true");
		// 是否开启代理
//		properties.put("proxySet", "true");
//		properties.put("socksProxyHost", "127.0.0.1");
//		properties.put("socksProxyPort", "10808");

		Session session = Session.getInstance(properties, new Authenticator() {
			protected PasswordAuthentication getPasswordAuthentication() {
				return new PasswordAuthentication(mailSetting.getMailAccount(), mailSetting.getMailPwd());
			}
		});

		try {
			// 创建默认的MimeMessage对象
			MimeMessage message = new MimeMessage(session);
			// 设置发件人
			message.setFrom(new InternetAddress(mailSetting.getMailAccount()));
			// 设置收件人
			message.addRecipient(Message.RecipientType.TO, new InternetAddress(sendRecord.getAccount()));
			// 设置邮件主题
			message.setSubject("Verification Code", "UTF-8");
			// 设置邮件内容
			MimeBodyPart text = new MimeBodyPart();
			text.setContent("Your verification code is: " + sendRecord.getVerificationCode()
					+ ", please enter within 10 minutes", "text/html;charset=UTF-8");
			MimeMultipart mimeMultipart = new MimeMultipart();
			mimeMultipart.addBodyPart(text);
			mimeMultipart.setSubType("related");
			message.setContent(mimeMultipart);
			message.setSentDate(new Date());

			Transport.send(message);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return 发送成功;
	}

	public String sendSms2(VerificationCodeSendRecord smsSendRecord) {
		Map<String, Object> paramMap = new HashMap<>();
		paramMap.put("account", "dodo_otp");
		paramMap.put("password", "tixdt1H4kDT2zl7RSP2AM1B");
		paramMap.put("content", "Your verification code is: " + smsSendRecord.getVerificationCode()
				+ ", please enter within 10 minutes");
		paramMap.put("smstype", 0);
		paramMap.put("numbers", smsSendRecord.getPhoneAreaCode() + smsSendRecord.getAccount());

		String responseStr = "";
		boolean exceptionFlag = false;
		try {
			responseStr = HttpRequest.post("http://wdcloudapp.movek.net/sendsms")
					.body(JSONUtil.toJsonStr(paramMap)).execute().body();
		} catch (Exception e) {
			exceptionFlag = true;
			responseStr = e.getMessage();
			log.error("短信接口接口请求失败");
		}
		if (exceptionFlag) {
			return responseStr;
		}
		if (!JSONUtil.isTypeJSONObject(responseStr)) {
			return responseStr;
		}
		JSONObject jsonObject = JSONUtil.parseObj(responseStr);
		if (!jsonObject.containsKey("status")) {
			return responseStr;
		}
		if (jsonObject.getInt("status") != 0) {
			return responseStr;
		}
		return 发送成功;
	}

	public String sendSms(VerificationCodeSendRecord smsSendRecord) {
		List<Map<String, String>> phoneMap = new ArrayList<>();
		phoneMap.add(MapUtil.builder("phone", smsSendRecord.getPhoneAreaCode() + smsSendRecord.getAccount()).build());
		String key = "Saup5bcbexfaZVA1yPP1AYmLooZfGrxj";
		Map<String, Object> paramMap = new HashMap<>();
		paramMap.put("username", "Vvjxjt");
		paramMap.put("nonceStr", RandomUtil.randomString(32));
		paramMap.put("timestamp", System.currentTimeMillis());
		paramMap.put("signType", "MD5");
		paramMap.put("content", "Your verification code is " + smsSendRecord.getVerificationCode());
		paramMap.put("spNumber", RandomUtil.randomNumbers(6));
		paramMap.put("phones", phoneMap);

		StringBuilder signPlain = new StringBuilder();
		TreeMap<String, Object> map = new TreeMap<>(paramMap);
		for (Iterator<Entry<String, Object>> iterator = map.entrySet().iterator(); iterator.hasNext();) {
			Entry<String, Object> entry = iterator.next();
			signPlain.append(entry.getKey()).append("=").append(entry.getValue());
			if (iterator.hasNext()) {
				signPlain.append("&");
			}
		}
		signPlain.append("&key=" + key);
		System.out.println(signPlain.toString());
		paramMap.put("sign", new Digester(DigestAlgorithm.MD5).digestHex(signPlain.toString()));

		String responseStr = "";
		boolean exceptionFlag = false;
		try {
			responseStr = HttpRequest.post("http://183.178.45.166/ta-sms/openapi/submittal")
					.body(JSONUtil.toJsonStr(paramMap)).execute().body();
		} catch (Exception e) {
			exceptionFlag = true;
			responseStr = e.getMessage();
			log.error("短信接口接口请求失败");
		}
		if (exceptionFlag) {
			return responseStr;
		}
		if (!JSONUtil.isTypeJSONObject(responseStr)) {
			return responseStr;
		}
		JSONObject jsonObject = JSONUtil.parseObj(responseStr);
		if (!jsonObject.containsKey("code")) {
			return responseStr;
		}
		if (!jsonObject.getStr("code").equals("200")) {
			return jsonObject.getStr("message");
		}
		return 发送成功;
	}

	public String sign(Map<String, Object> paramMap, String key) {
		StringBuilder sign = new StringBuilder();
		TreeMap<String, Object> map = new TreeMap<>(paramMap);
		for (Entry<String, Object> entry : map.entrySet()) {
			sign.append(entry.getKey()).append(entry.getValue());
		}
		sign.append(key);
		return new Digester(DigestAlgorithm.MD5).digestHex(sign.toString());
	}

}
