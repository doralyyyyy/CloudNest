package com.clouddrive.config;

import com.clouddrive.module.file.service.RecycleBinService;
import com.clouddrive.module.file.service.UploadTaskService;
import com.clouddrive.module.file.entity.UploadTask;
import com.clouddrive.module.share.service.FileShareService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SchedulingTasks {

	private final AppProperties appProperties;
	private final UploadTaskService uploadTaskService;
	private final RecycleBinService recycleBinService;
	private final FileShareService fileShareService;

	@Scheduled(cron = "0 0/30 * * * ?")
	public void cleanupUploadTasks() {
		int count = 0;
		for (UploadTask task : uploadTaskService.listExpiredTasks(LocalDateTime.now())) {
			uploadTaskService.deleteByUploadId(task.getUploadId());
			uploadTaskService.deleteAllChunkFiles(task.getUploadId());
			count++;
		}
		log.info("cleanup upload tasks, count={}", count);
	}

	@Scheduled(cron = "0 0 2 * * ?")
	public void cleanupRecycleBin() {
		recycleBinService.clearExpired(appProperties.getRecycleBin().getKeepDays());
		log.info("cleanup recycle bin, keepDays={}", appProperties.getRecycleBin().getKeepDays());
	}

	@Scheduled(cron = "0 0 3 * * ?")
	public void cleanupShares() {
		fileShareService.cleanupExpiredShares();
		log.info("cleanup shares");
	}
}
