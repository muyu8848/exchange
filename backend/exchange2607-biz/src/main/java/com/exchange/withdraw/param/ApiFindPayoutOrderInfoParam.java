package com.c2cpay.payout.param;

import java.text.MessageFormat;

import javax.validation.constraints.NotBlank;

import com.c2cpay.common.exception.BizException;

import cn.hutool.crypto.digest.DigestAlgorithm;
import cn.hutool.crypto.digest.Digester;
import lombok.Data;

@Data
public class ApiFindPayoutOrderInfoParam {

	@NotBlank
	private String merchantNum;

	@NotBlank
	private String orderNo;

	@NotBlank
	private String sign;

	public void validSign(String apiSecretKey) {
		String sign = MessageFormat.format("merchantNum={0}&orderNo={1}&key={2}", this.getMerchantNum(),
				this.getOrderNo(), apiSecretKey);
		sign = new Digester(DigestAlgorithm.MD5).digestHex(sign);
		if (!sign.equals(this.getSign())) {
			throw new BizException("签名不正确");
		}
	}

}
