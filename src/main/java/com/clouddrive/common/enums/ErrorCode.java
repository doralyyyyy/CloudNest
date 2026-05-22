package com.clouddrive.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
	SUCCESS(200, "success"),
	BAD_REQUEST(400, "bad request"),
	UNAUTHORIZED(401, "unauthorized"),
	FORBIDDEN(403, "forbidden"),
	NOT_FOUND(404, "not found"),
	CONFLICT(409, "conflict"),
	FILE_TOO_LARGE(413, "file too large"),
	INTERNAL_ERROR(500, "internal error"),
	USERNAME_EXISTS(10001, "username already exists"),
	USERNAME_OR_PASSWORD_ERROR(10002, "username or password error"),
	USER_DISABLED(10003, "user disabled"),
	FILE_NOT_FOUND(20001, "file not found"),
	FOLDER_NOT_FOUND(20002, "folder not found"),
	DUPLICATE_FILE_NAME(20003, "duplicate file name"),
	QUOTA_NOT_ENOUGH(20004, "quota not enough"),
	UPLOAD_TASK_NOT_FOUND(20005, "upload task not found"),
	CHUNK_INCOMPLETE(20006, "chunk incomplete"),
	SHARE_NOT_FOUND(30001, "share not found"),
	SHARE_EXPIRED(30002, "share expired"),
	EXTRACT_CODE_ERROR(30003, "extract code error"),
	SHARE_CANCELED(30004, "share canceled");

	private final int code;
	private final String message;
}
