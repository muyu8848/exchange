package com.aicompute.compute.param;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import lombok.Data;

/**
 * 客户端撤回申请（未托管）或提交退托申请（已托管）参数。
 */
@Data
public class CancelHostingApplicationParam {

	/** 服务端注入的当前会员 */
	private String memberAccountId;

	@NotBlank
	private String id;

	/** 撤回或退托原因；已托管申请退托时必填 */
	@Size(max = 255)
	private String reason;

}
