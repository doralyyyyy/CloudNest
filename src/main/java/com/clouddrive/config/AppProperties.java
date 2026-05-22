package com.clouddrive.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "cloud-drive")
public class AppProperties {

	private Security security = new Security();
	private Storage storage = new Storage();
	private Upload upload = new Upload();
	private RecycleBin recycleBin = new RecycleBin();
	private Share share = new Share();
	private Quota quota = new Quota();

	@Data
	public static class Security {
		private String jwtSecret;
		private long jwtExpireSeconds = 86400;
	}

	@Data
	public static class Storage {
		private String endpoint;
		private String accessKey;
		private String secretKey;
		private String bucket = "cloud-drive";
		private String previewBucket = "cloud-drive";
		private boolean secure = false;
	}

	@Data
	public static class Upload {
		private long maxFileSizeMb = 2048;
		private long chunkSizeMb = 10;
		private int taskExpireDays = 3;
	}

	@Data
	public static class RecycleBin {
		private int keepDays = 30;
	}

	@Data
	public static class Share {
		private int defaultExtractCodeLength = 4;
	}

	@Data
	public static class Quota {
		private long defaultUserQuotaBytes = 5L * 1024 * 1024 * 1024;
	}
}
