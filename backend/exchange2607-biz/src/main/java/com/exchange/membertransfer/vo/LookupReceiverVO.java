package com.c2cpay.membertransfer.vo;

import lombok.Data;

@Data
public class LookupReceiverVO {

	private String walletAddr;

	private String nickName;

	private Boolean valid;

	public static LookupReceiverVO invalid() {
		LookupReceiverVO vo = new LookupReceiverVO();
		vo.setValid(false);
		return vo;
	}

	public static LookupReceiverVO build(String walletAddr, String nickName) {
		LookupReceiverVO vo = new LookupReceiverVO();
		vo.setWalletAddr(walletAddr);
		vo.setNickName(nickName);
		vo.setValid(true);
		return vo;
	}

}
