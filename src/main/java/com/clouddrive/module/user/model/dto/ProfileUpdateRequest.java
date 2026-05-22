package com.clouddrive.module.user.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProfileUpdateRequest {

	@Size(max = 64, message = "nickname too long")
	private String nickname;

	@Email(message = "email invalid")
	@Size(max = 128, message = "email too long")
	private String email;

	@Size(max = 32, message = "phone too long")
	private String phone;

	@Size(max = 512, message = "avatarUrl too long")
	private String avatarUrl;
}
