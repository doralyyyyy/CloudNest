package com.clouddrive.module.user.controller;

import com.clouddrive.common.annotation.OperationLog;
import com.clouddrive.common.model.Result;
import com.clouddrive.module.user.model.dto.ProfileUpdateRequest;
import com.clouddrive.module.user.model.vo.QuotaVO;
import com.clouddrive.module.user.model.vo.UserVO;
import com.clouddrive.module.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
@Validated
public class UserController {

	private final UserService userService;

	@GetMapping("/quota")
	public Result<QuotaVO> quota() {
		return Result.success(userService.getCurrentQuota());
	}

	@GetMapping("/profile")
	public Result<UserVO> profile() {
		return Result.success(userService.getCurrentUserVO());
	}

	@PutMapping("/profile")
	@OperationLog(module = "user", operation = "updateProfile")
	public Result<Void> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
		userService.updateProfile(request.getNickname(), request.getEmail(), request.getPhone(), request.getAvatarUrl());
		return Result.success(null);
	}

	@PostMapping("/avatar")
	@OperationLog(module = "user", operation = "uploadAvatar")
	public Result<String> avatar(@RequestBody ProfileUpdateRequest request) {
		String avatarUrl = request.getAvatarUrl();
		userService.updateProfile(null, null, null, avatarUrl);
		return Result.success(avatarUrl);
	}
}
