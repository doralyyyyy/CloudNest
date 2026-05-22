package com.clouddrive.module.file.service;

import com.clouddrive.module.file.entity.UploadTask;
import java.util.List;

public interface UploadTaskService {

	UploadTask save(UploadTask task);

	UploadTask getByUploadId(String uploadId);

	void update(UploadTask task);

	void deleteByUploadId(String uploadId);

	List<String> getUploadedChunks(String uploadId);

	void cacheUploadedChunk(String uploadId, String chunkIndex);
}
