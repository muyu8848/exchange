package com.c2cpay.usdtdeposit.vo;

import lombok.Data;

@Data
public class BatchImportUsdtDepositAddressResultVO {

	private int successCount;

	private int skipExistsCount;

	private int skipDuplicateCount;

}
