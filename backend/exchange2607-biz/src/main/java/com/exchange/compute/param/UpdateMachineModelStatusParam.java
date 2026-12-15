package com.aicompute.compute.param;

import javax.validation.constraints.NotBlank;

import lombok.Data;

/**
 * 后台机型上下架参数。status 取值见 Constant.启用状态_启用 / 启用状态_停用。
 */
@Data
public class UpdateMachineModelStatusParam {

	@NotBlank
	private String id;

	@NotBlank
	private String status;

}
