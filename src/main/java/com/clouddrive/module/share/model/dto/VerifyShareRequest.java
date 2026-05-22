package com.clouddrive.module.share.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VerifyShareRequest {

	@NotBlank(message = "extractCode is required")
	@Size(max = 16, message = "extractCode too long")
	private String extractCode;

	private Long targetParentId = 0L;
}
