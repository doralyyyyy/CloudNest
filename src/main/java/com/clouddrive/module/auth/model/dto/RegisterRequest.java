package com.clouddrive.module.auth.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

	@NotBlank(message = "username is required")
	@Size(max = 64, message = "username too long")
	private String username;

	@NotBlank(message = "password is required")
	@Size(min = 8, max = 64, message = "password length must be between 8 and 64")
	private String password;

	@NotBlank(message = "nickname is required")
	@Size(max = 64, message = "nickname too long")
	private String nickname;

	@Size(max = 128, message = "email too long")
	private String email;

	@Size(max = 32, message = "phone too long")
	private String phone;
}
