package com.clouddrive.module.auth.service;

import com.clouddrive.module.auth.model.dto.ChangePasswordRequest;
import com.clouddrive.module.auth.model.dto.LoginRequest;
import com.clouddrive.module.auth.model.dto.RegisterRequest;
import com.clouddrive.module.auth.model.vo.LoginVO;
import com.clouddrive.module.user.entity.SysUser;

public interface AuthService {

	SysUser register(RegisterRequest request);

	LoginVO login(LoginRequest request);

	void logout(String token);

	SysUser currentUser();

	void changePassword(ChangePasswordRequest request);
}
