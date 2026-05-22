package com.clouddrive.module.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.common.constant.AppConstants;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.enums.UserStatus;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.util.JwtUtil;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.infrastructure.redis.RedisKeys;
import com.clouddrive.infrastructure.redis.RedisService;
import com.clouddrive.module.auth.model.dto.ChangePasswordRequest;
import com.clouddrive.module.auth.model.dto.LoginRequest;
import com.clouddrive.module.auth.model.dto.RegisterRequest;
import com.clouddrive.module.auth.model.vo.LoginVO;
import com.clouddrive.module.auth.service.AuthService;
import com.clouddrive.module.user.entity.SysUser;
import com.clouddrive.module.user.mapper.SysUserMapper;
import com.clouddrive.module.user.service.UserService;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

	private final SysUserMapper sysUserMapper;
	private final UserService userService;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;
	private final RedisService redisService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public SysUser register(RegisterRequest request) {
		SysUser exists = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername()));
		if (exists != null) {
			throw new BusinessException(ErrorCode.USERNAME_EXISTS);
		}
		SysUser user = new SysUser();
		user.setUsername(request.getUsername());
		user.setPassword(passwordEncoder.encode(request.getPassword()));
		user.setNickname(request.getNickname());
		user.setEmail(request.getEmail());
		user.setPhone(request.getPhone());
		user.setRole(AppConstants.USER_ROLE);
		user.setStatus(UserStatus.ACTIVE.getCode());
		user.setTotalQuota(AppConstants.DEFAULT_QUOTA_BYTES);
		user.setUsedQuota(0L);
		userService.save(user);
		return user;
	}

	@Override
	public LoginVO login(LoginRequest request) {
		SysUser user = userService.getByUsername(request.getUsername());
		if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
			throw new BusinessException(ErrorCode.USERNAME_OR_PASSWORD_ERROR);
		}
		if (Integer.valueOf(UserStatus.DISABLED.getCode()).equals(user.getStatus())) {
			throw new BusinessException(ErrorCode.USER_DISABLED);
		}
		String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRole());
		return new LoginVO(token, "Bearer");
	}

	@Override
	public void logout(String token) {
		redisService.set(RedisKeys.LOGIN_TOKEN_BLACKLIST + token, Boolean.TRUE, Duration.ofSeconds(24 * 60 * 60));
	}

	@Override
	public SysUser currentUser() {
		return userService.getCurrentUser();
	}

	@Override
	public void changePassword(ChangePasswordRequest request) {
		userService.updatePassword(request.getOldPassword(), request.getNewPassword());
	}
}
