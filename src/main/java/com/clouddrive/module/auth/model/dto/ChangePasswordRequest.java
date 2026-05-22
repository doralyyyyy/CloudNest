package com.clouddrive.module.auth.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangePasswordRequest {

	@NotBlank(message = "oldPassword is required")
	private String oldPassword;

	@NotBlank(message = "newPassword is required")
	@Size(min = 8, max = 64, message = "newPassword length must be between 8 and 64")
	private String newPassword;
}
