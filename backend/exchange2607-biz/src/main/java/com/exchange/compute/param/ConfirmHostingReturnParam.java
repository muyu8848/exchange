package com.aicompute.compute.param;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import lombok.Data;

/**
 * 后台确认会员退托申请参数。
 */
@Data
public class ConfirmHostingReturnParam {

	@NotBlank
	private String id;

	/** 是否同意退托 */
	@NotNull
	private Boolean approved;

	/** 审核意见 */
	@Size(max = 255)
	private String remark;

}
