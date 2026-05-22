package com.clouddrive.module.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.clouddrive.module.auth.model.dto.LoginRequest;
import com.clouddrive.module.auth.model.dto.RegisterRequest;
import com.clouddrive.module.auth.service.AuthService;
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
}
