package com.clouddrive.module.file.service;

import com.clouddrive.module.file.model.dto.ChunkInitRequest;
import com.clouddrive.module.file.model.dto.InstantUploadCheckRequest;
import com.clouddrive.module.file.model.vo.UploadInitVO;
import com.clouddrive.module.file.model.vo.UploadStatusVO;
import org.springframework.web.multipart.MultipartFile;

public interface UploadService {

	void simpleUpload(Long userId, Long parentId, String fileName, String fileMd5, MultipartFile file);

	boolean instantUploadCheck(Long userId, InstantUploadCheckRequest request);

	void instantUpload(Long userId, InstantUploadCheckRequest request);

	UploadInitVO initChunkUpload(Long userId, ChunkInitRequest request);

	void uploadChunk(Long userId, String uploadId, Integer chunkIndex, MultipartFile chunkFile);

	UploadStatusVO buildStatus(com.clouddrive.module.file.entity.UploadTask task);

	void mergeChunks(Long userId, String uploadId);

	void cancelUpload(Long userId, String uploadId);
}
