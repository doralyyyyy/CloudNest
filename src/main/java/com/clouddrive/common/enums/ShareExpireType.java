package com.clouddrive.common.enums;

import java.time.Duration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ShareExpireType {
	DAY_1(Duration.ofDays(1)),
	DAY_7(Duration.ofDays(7)),
	DAY_30(Duration.ofDays(30)),
	PERMANENT(null);

	private final Duration duration;
}
