package com.clouddrive.common.exception;

import com.clouddrive.common.model.Result;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<Result<Void>> handleBusiness(BusinessException ex) {
		return ResponseEntity.status(HttpStatus.OK).body(Result.fail(ex.getCode(), ex.getMessage()));
	}

	@ExceptionHandler({MethodArgumentNotValidException.class, BindException.class, ConstraintViolationException.class})
	public ResponseEntity<Result<Void>> handleValidation(Exception ex) {
		String message = "invalid request";
		if (ex instanceof MethodArgumentNotValidException manv && manv.getBindingResult().hasErrors()) {
			message = manv.getBindingResult().getAllErrors().get(0).getDefaultMessage();
		} else if (ex instanceof BindException be && be.getBindingResult().hasErrors()) {
			message = be.getBindingResult().getAllErrors().get(0).getDefaultMessage();
		} else if (ex instanceof ConstraintViolationException cve) {
			message = cve.getConstraintViolations().stream().map(v -> v.getMessage()).collect(Collectors.joining("; "));
		}
		return ResponseEntity.badRequest().body(Result.fail(400, message));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Result<Void>> handleOther(Exception ex) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Result.fail(500, ex.getMessage()));
	}
}
