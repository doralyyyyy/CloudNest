package com.clouddrive.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UserStatus {
	ACTIVE(1),
	DISABLED(0);

	private final int code;
}
