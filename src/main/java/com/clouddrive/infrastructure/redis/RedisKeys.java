package com.clouddrive.infrastructure.redis;

public final class RedisKeys {

	private RedisKeys() {
	}

	public static final String LOGIN_TOKEN_BLACKLIST = "login:token:blacklist:";
	public static final String UPLOAD_TASK = "upload:task:";
	public static final String UPLOAD_CHUNKS = "upload:chunks:";
	public static final String SHARE_VERIFY = "share:verify:";
	public static final String CAPTCHA = "captcha:";
	public static final String FILE_PREVIEW_URL = "file:preview:url:";
	public static final String QUOTA_LOCK = "quota:lock:";
}
