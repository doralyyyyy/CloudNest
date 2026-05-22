package com.clouddrive.common.annotation;

import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.util.UserContextHolder;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AspectSecurity {

	@Before("@within(com.clouddrive.common.annotation.RequireLogin) || @annotation(com.clouddrive.common.annotation.RequireLogin)")
	public void requireLogin(JoinPoint joinPoint) {
		if (UserContextHolder.getUserId() == null) {
			throw new BusinessException(ErrorCode.UNAUTHORIZED);
		}
	}

	@Before("@within(com.clouddrive.common.annotation.RequireAdmin) || @annotation(com.clouddrive.common.annotation.RequireAdmin)")
	public void requireAdmin(JoinPoint joinPoint) {
		if (!"ADMIN".equalsIgnoreCase(UserContextHolder.getRole())) {
			throw new BusinessException(ErrorCode.FORBIDDEN);
		}
	}
}
