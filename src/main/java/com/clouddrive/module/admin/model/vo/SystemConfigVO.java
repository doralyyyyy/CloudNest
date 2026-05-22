package com.clouddrive.module.admin.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class SystemConfigVO {

	private Long maxUploadFileSizeMb;
	private Long uploadChunkSizeMb;
	private Integer uploadTaskExpireDays;
	private Integer recycleBinKeepDays;
	private Long defaultUserQuotaBytes;
	private String minioBucket;
}
