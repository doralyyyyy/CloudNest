package com.clouddrive.module.file.service;

import com.clouddrive.module.file.entity.UploadTask;
import java.util.List;
import java.nio.file.Path;
import java.time.LocalDateTime;

public interface UploadTaskService {

	UploadTask save(UploadTask task);

	UploadTask getByUploadId(String uploadId);

	void update(UploadTask task);

	void deleteByUploadId(String uploadId);

	List<UploadTask> listExpiredTasks(LocalDateTime now);

	List<String> getUploadedChunks(String uploadId);

	void cacheUploadedChunk(String uploadId, String chunkIndex);

	void saveChunkFile(String uploadId, Integer chunkIndex, Path chunkPath);

	Path getChunkFile(String uploadId, Integer chunkIndex);

	void deleteChunkFile(String uploadId, Integer chunkIndex);

	void deleteAllChunkFiles(String uploadId);
}
