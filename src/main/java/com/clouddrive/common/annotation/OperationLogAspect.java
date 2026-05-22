package com.clouddrive.common.annotation;

import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.module.operation.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

	private final OperationLogService operationLogService;

	@AfterReturning(pointcut = "@annotation(operationLog)", returning = "result")
	public void afterSuccess(JoinPoint joinPoint, com.clouddrive.common.annotation.OperationLog operationLog, Object result) {
		save(operationLog.module(), operationLog.operation(), 1, null);
	}

	@AfterThrowing(pointcut = "@annotation(operationLog)", throwing = "ex")
	public void afterError(JoinPoint joinPoint, com.clouddrive.common.annotation.OperationLog operationLog, Throwable ex) {
		save(operationLog.module(), operationLog.operation(), 0, ex.getMessage());
	}

	private void save(String module, String operation, Integer status, String errorMessage) {
		com.clouddrive.module.operation.entity.OperationLog log = new com.clouddrive.module.operation.entity.OperationLog();
		log.setUserId(UserContextHolder.getUserId());
		log.setUsername(UserContextHolder.getUsername());
		log.setModule(module);
		log.setOperation(operation);
		HttpServletRequest request = getRequest();
		if (request != null) {
			log.setRequestMethod(request.getMethod());
			log.setRequestUri(request.getRequestURI());
			log.setIp(request.getRemoteAddr());
			log.setUserAgent(request.getHeader("User-Agent"));
		}
		log.setStatus(status);
		log.setErrorMessage(errorMessage);
		operationLogService.save(log);
	}

	private HttpServletRequest getRequest() {
		ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
		return attributes == null ? null : attributes.getRequest();
	}
}
