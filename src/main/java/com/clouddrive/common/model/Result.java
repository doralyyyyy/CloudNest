package com.clouddrive.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> {

	private int code;
	private String message;
	private T data;

	public static <T> Result<T> success(T data) {
		return new Result<>(200, "success", data);
	}

	public static <T> Result<T> success(String message, T data) {
		return new Result<>(200, message, data);
	}

	public static <T> Result<T> fail(int code, String message) {
		return new Result<>(code, message, null);
	}

	public static <T> Result<T> fail(int code, String message, T data) {
		return new Result<>(code, message, data);
	}
}
