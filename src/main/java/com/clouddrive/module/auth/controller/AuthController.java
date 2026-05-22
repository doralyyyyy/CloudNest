package com.clouddrive.module.auth.controller;

import com.clouddrive.common.annotation.OperationLog;
import com.clouddrive.common.model.Result;
import com.clouddrive.module.auth.model.dto.ChangePasswordRequest;
import com.clouddrive.module.auth.model.dto.LoginRequest;
import com.clouddrive.module.auth.model.dto.RegisterRequest;
import com.clouddrive.module.auth.model.vo.LoginVO;
import com.clouddrive.module.auth.service.AuthService;
import com.clouddrive.module.user.entity.SysUser;
import com.clouddrive.module.user.model.vo.UserVO;
import com.clouddrive.module.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;
	private final UserService userService;

	@PostMapping("/register")
	@OperationLog(module = "auth", operation = "register")
	public Result<UserVO> register(@Valid @RequestBody RegisterRequest request) {
		return Result.success(toVO(authService.register(request)));
	}

	@PostMapping("/login")
	@OperationLog(module = "auth", operation = "login")
	public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
		return Result.success(authService.login(request));
	}

	@PostMapping("/logout")
	public Result<Void> logout(@RequestHeader(name = "Authorization", required = false) String authorization) {
		if (authorization != null && authorization.startsWith("Bearer ")) {
			authService.logout(authorization.substring(7));
		}
		return Result.success(null);
	}

	@GetMapping("/me")
	public Result<UserVO> me() {
		return Result.success(userService.getCurrentUserVO());
	}

	@PutMapping("/password")
	public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
		authService.changePassword(request);
		return Result.success(null);
	}

	private UserVO toVO(SysUser user) {
		UserVO vo = new UserVO();
		vo.setId(user.getId());
		vo.setUsername(user.getUsername());
		vo.setNickname(user.getNickname());
		vo.setEmail(user.getEmail());
		vo.setPhone(user.getPhone());
		vo.setAvatarUrl(user.getAvatarUrl());
		vo.setRole(user.getRole());
		vo.setStatus(user.getStatus());
		vo.setTotalQuota(user.getTotalQuota());
		vo.setUsedQuota(user.getUsedQuota());
		return vo;
	}
}
