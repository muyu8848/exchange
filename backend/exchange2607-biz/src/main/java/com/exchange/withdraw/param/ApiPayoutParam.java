package com.c2cpay.payout.param;

import java.math.BigDecimal;
import java.text.MessageFormat;

import javax.validation.constraints.NotBlank;

import com.c2cpay.common.exception.BizException;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.crypto.digest.DigestAlgorithm;
import cn.hutool.crypto.digest.Digester;
import lombok.Data;

@Data
public class ApiPayoutParam {

	@NotBlank
	private String ipAddr;

	@NotBlank
	private String merchantNum;

	@NotBlank
	private String orderNo;

	@NotBlank
	private String amount;

	@NotBlank
	private String walletAddr;

	private String playerAccount;

	private String notifyUrl;

	@NotBlank
	private String sign;

	public void validParamAndSign(String apiSecretKey) {
		if (!NumberUtil.isNumber(this.getAmount())) {
			throw new BizException("金额格式不正确");
		}
		if (Double.parseDouble(this.getAmount()) <= 0) {
			throw new BizException("金额不能小于或等于0");
		}
		String sign = MessageFormat.format("amount={0}&merchantNum={1}&orderNo={2}&walletAddr={3}&key={4}",
				this.getAmount(), this.getMerchantNum(), this.getOrderNo(), this.getWalletAddr(), apiSecretKey);
		sign = new Digester(DigestAlgorithm.MD5).digestHex(sign);
		if (!sign.equals(this.getSign())) {
			throw new BizException("签名不正确");
		}
	}

	public PayoutParam convertToMerchantPayoutParam(String merchantId) {
		PayoutParam param = new PayoutParam();
		param.setIpAddr(this.getIpAddr());
		param.setMerchantId(merchantId);
		param.setAmount(new BigDecimal(this.getAmount()));
		param.setMerchantOrderNo(this.getOrderNo());
		param.setWalletAddr(this.getWalletAddr());
		param.setPlayerAccount(this.getPlayerAccount());
		param.setNotifyUrl(this.getNotifyUrl());
		return param;
	}

}
