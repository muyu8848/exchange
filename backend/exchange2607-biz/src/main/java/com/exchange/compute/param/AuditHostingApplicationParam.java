package com.aicompute.compute.param;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import lombok.Data;

/**
 * 后台审核托管申请参数：通过、驳回、强制退托共用。
 */
@Data
public class AuditHostingApplicationParam {

	@NotBlank
	private String id;

	/** 审核意见 */
	@Size(max = 255)
	private String remark;

}
