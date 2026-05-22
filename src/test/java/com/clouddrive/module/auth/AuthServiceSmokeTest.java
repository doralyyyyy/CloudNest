package com.clouddrive.module.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.clouddrive.module.auth.model.dto.LoginRequest;
import com.clouddrive.module.auth.model.dto.RegisterRequest;
import com.clouddrive.module.auth.model.vo.LoginVO;
import com.clouddrive.module.auth.service.AuthService;
import com.clouddrive.module.user.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AuthServiceSmokeTest {

	@Autowired
	private AuthService authService;

	@Test
	void contextLoads() {
		assertThat(authService).isNotNull();
	}

	@Test
	void registerAndLogin() {
		RegisterRequest registerRequest = new RegisterRequest();
		registerRequest.setUsername("u" + System.nanoTime());
		registerRequest.setPassword("password123");
		registerRequest.setNickname("New User");

		SysUser registered = authService.register(registerRequest);
		assertThat(registered.getId()).isNotNull();

		LoginRequest loginRequest = new LoginRequest();
		loginRequest.setUsername(registerRequest.getUsername());
		loginRequest.setPassword(registerRequest.getPassword());

		LoginVO login = authService.login(loginRequest);
		assertThat(login.getToken()).isNotBlank();
		assertThat(login.getTokenType()).isEqualTo("Bearer");
	}
}
