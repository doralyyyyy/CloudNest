package com.clouddrive.module.admin.model.vo;

import lombok.Data;

@Data
public class AdminStatisticsVO {

	private long userTotal;
	private long fileTotal;
	private long physicalFileSize;
	private long logicalFileSize;
	private long todayUploadCount;
	private long todayShareCount;
}
