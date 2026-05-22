package com.clouddrive.common.exception;

import com.clouddrive.common.enums.ErrorCode;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

	private final int code;

	public BusinessException(int code, String message) {
		super(message);
		this.code = code;
	}

	public BusinessException(String message) {
		this(500, message);
	}

	public BusinessException(ErrorCode errorCode) {
		this(errorCode.getCode(), errorCode.getMessage());
	}
}
