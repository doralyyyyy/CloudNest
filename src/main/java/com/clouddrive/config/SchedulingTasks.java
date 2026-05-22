package com.clouddrive.config;

import com.clouddrive.module.file.service.RecycleBinService;
import com.clouddrive.module.file.service.UploadTaskService;
import com.clouddrive.module.share.service.FileShareService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SchedulingTasks {

	private final UploadTaskService uploadTaskService;
	private final RecycleBinService recycleBinService;
	private final FileShareService fileShareService;

	@Scheduled(cron = "0 0/30 * * * ?")
	public void cleanupUploadTasks() {
		log.info("cleanup upload tasks");
	}

	@Scheduled(cron = "0 0 2 * * ?")
	public void cleanupRecycleBin() {
		log.info("cleanup recycle bin");
	}

	@Scheduled(cron = "0 0 3 * * ?")
	public void cleanupShares() {
		log.info("cleanup shares");
	}
}
