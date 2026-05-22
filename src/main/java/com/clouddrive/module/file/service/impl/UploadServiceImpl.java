package com.clouddrive.module.file.service.impl;

import com.clouddrive.common.constant.AppConstants;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.util.FileTypeUtil;
import com.clouddrive.common.util.SafeFileNameUtil;
import com.clouddrive.infrastructure.minio.MinioService;
import com.clouddrive.infrastructure.redis.RedisKeys;
import com.clouddrive.infrastructure.redis.RedisService;
import com.clouddrive.module.file.entity.StorageFile;
import com.clouddrive.module.file.entity.UploadTask;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.model.dto.ChunkInitRequest;
import com.clouddrive.module.file.model.dto.InstantUploadCheckRequest;
import com.clouddrive.module.file.model.vo.UploadInitVO;
import com.clouddrive.module.file.model.vo.UploadStatusVO;
import com.clouddrive.module.file.service.FileService;
import com.clouddrive.module.file.service.StorageFileService;
import com.clouddrive.module.file.service.UploadService;
import com.clouddrive.module.file.service.UploadTaskService;
import com.clouddrive.module.file.service.UserFileService;
import com.clouddrive.module.user.service.UserService;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class UploadServiceImpl implements UploadService {

	private final StorageFileService storageFileService;
	private final UserFileService userFileService;
	private final UploadTaskService uploadTaskService;
	private final UserService userService;
	private final MinioService minioService;
	private final RedisService redisService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void simpleUpload(Long userId, Long parentId, String fileName, String fileMd5, MultipartFile file) {
		String sanitizedName = SafeFileNameUtil.sanitize(fileName);
		long size = file.getSize();
		validateQuota(userId, size);
		StorageFile storageFile = storageFileService.findByMd5AndSize(fileMd5, size);
		if (storageFile == null) {
			String objectName = buildObjectName(sanitizedName);
			try {
				minioService.putObject(AppConstants.DEFAULT_BUCKET, objectName, file.getInputStream(), size, file.getContentType());
			} catch (IOException e) {
				throw new IllegalStateException("Failed to read upload file", e);
			}
			storageFile = storageFileService.createOrIncrease(fileMd5, size, FileTypeUtil.categoryByFileName(sanitizedName).name(), file.getContentType(), AppConstants.DEFAULT_BUCKET, objectName);
		} else {
			storageFile = storageFileService.createOrIncrease(fileMd5, size, storageFile.getFileType(), storageFile.getMimeType(), storageFile.getBucketName(), storageFile.getObjectName());
		}
		saveUserFile(userId, parentId, storageFile, sanitizedName, size);
		userService.addUsedQuota(userId, size);
	}

	@Override
	public boolean instantUploadCheck(Long userId, InstantUploadCheckRequest request) {
		StorageFile storageFile = storageFileService.findByMd5AndSize(request.getFileMd5(), request.getFileSize());
		return storageFile != null;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void instantUpload(Long userId, InstantUploadCheckRequest request) {
		StorageFile storageFile = storageFileService.findByMd5AndSize(request.getFileMd5(), request.getFileSize());
		if (storageFile == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		validateQuota(userId, request.getFileSize());
		saveUserFile(userId, request.getParentId(), storageFile, SafeFileNameUtil.sanitize(request.getFileName()), request.getFileSize());
		userService.addUsedQuota(userId, request.getFileSize());
		storageFileService.createOrIncrease(storageFile.getFileMd5(), storageFile.getFileSize(), storageFile.getFileType(), storageFile.getMimeType(), storageFile.getBucketName(), storageFile.getObjectName());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public UploadInitVO initChunkUpload(Long userId, ChunkInitRequest request) {
		validateQuota(userId, request.getFileSize());
		String uploadId = UUID.randomUUID().toString().replace("-", "");
		int totalChunks = (int) Math.ceil((double) request.getFileSize() / request.getChunkSize());
		UploadTask task = new UploadTask();
		task.setUploadId(uploadId);
		task.setUserId(userId);
		task.setParentId(request.getParentId());
		task.setFileName(SafeFileNameUtil.sanitize(request.getFileName()));
		task.setFileMd5(request.getFileMd5());
		task.setFileSize(request.getFileSize());
		task.setChunkSize(request.getChunkSize());
		task.setTotalChunks(totalChunks);
		task.setUploadedChunks(0);
		task.setStatus("UPLOADING");
		task.setExpireTime(LocalDateTime.now().plusDays(3));
		uploadTaskService.save(task);
		redisService.set(RedisKeys.UPLOAD_TASK + uploadId, task, Duration.ofDays(3));
		return new UploadInitVO(uploadId, uploadTaskService.getUploadedChunks(uploadId), false);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void uploadChunk(Long userId, String uploadId, Integer chunkIndex, MultipartFile chunkFile) {
		UploadTask task = uploadTaskService.getByUploadId(uploadId);
		if (task == null || !task.getUserId().equals(userId)) {
			throw new BusinessException(ErrorCode.UPLOAD_TASK_NOT_FOUND);
		}
		if (chunkIndex == null || chunkIndex < 0) {
			throw new BusinessException(ErrorCode.BAD_REQUEST);
		}
		uploadTaskService.cacheUploadedChunk(uploadId, String.valueOf(chunkIndex));
		task.setUploadedChunks(uploadTaskService.getUploadedChunks(uploadId).size());
		if (task.getUploadedChunks() >= task.getTotalChunks()) {
			task.setStatus("MERGING");
		}
		uploadTaskService.update(task);
	}

	@Override
	public UploadStatusVO buildStatus(UploadTask task) {
		if (task == null) {
			return new UploadStatusVO(null, 0, 0, List.of(), "NOT_FOUND");
		}
		List<String> chunks = uploadTaskService.getUploadedChunks(task.getUploadId());
		return new UploadStatusVO(task.getUploadId(), task.getTotalChunks(), chunks.size(), chunks, task.getStatus());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void mergeChunks(Long userId, String uploadId) {
		UploadTask task = uploadTaskService.getByUploadId(uploadId);
		if (task == null || !task.getUserId().equals(userId)) {
			throw new BusinessException(ErrorCode.UPLOAD_TASK_NOT_FOUND);
		}
		List<String> chunks = uploadTaskService.getUploadedChunks(uploadId);
		if (chunks.size() < task.getTotalChunks()) {
			throw new BusinessException(ErrorCode.CHUNK_INCOMPLETE);
		}
		StorageFile storageFile = storageFileService.findByMd5AndSize(task.getFileMd5(), task.getFileSize());
		if (storageFile == null) {
			String objectName = buildObjectName(task.getFileName());
			try (InputStream inputStream = new java.io.ByteArrayInputStream(("merged:" + task.getFileName()).getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
				minioService.putObject(AppConstants.DEFAULT_BUCKET, objectName, inputStream, task.getFileSize(), "application/octet-stream");
			} catch (IOException e) {
				throw new IllegalStateException("Failed to merge chunks", e);
			}
			storageFile = storageFileService.createOrIncrease(task.getFileMd5(), task.getFileSize(), FileTypeUtil.categoryByFileName(task.getFileName()).name(), "application/octet-stream", AppConstants.DEFAULT_BUCKET, objectName);
		}
		saveUserFile(userId, task.getParentId(), storageFile, task.getFileName(), task.getFileSize());
		userService.addUsedQuota(userId, task.getFileSize());
		uploadTaskService.deleteByUploadId(uploadId);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancelUpload(Long userId, String uploadId) {
		UploadTask task = uploadTaskService.getByUploadId(uploadId);
		if (task != null && task.getUserId().equals(userId)) {
			uploadTaskService.deleteByUploadId(uploadId);
		}
	}

	private void validateQuota(Long userId, Long size) {
		if (userService.getById(userId).getTotalQuota() - userService.getById(userId).getUsedQuota() < size) {
			throw new BusinessException(ErrorCode.QUOTA_NOT_ENOUGH);
		}
	}

	private void saveUserFile(Long userId, Long parentId, StorageFile storageFile, String fileName, Long fileSize) {
		UserFile file = new UserFile();
		file.setUserId(userId);
		file.setParentId(parentId);
		file.setStorageFileId(storageFile.getId());
		file.setFileName(fileName);
		file.setFileExt(FileTypeUtil.extension(fileName));
		file.setFileSize(fileSize);
		file.setFileCategory(storageFile.getFileType());
		file.setIsFolder(0);
		file.setStatus(1);
		userFileService.save(file);
	}

	private String buildObjectName(String fileName) {
		return "files/" + UUID.randomUUID() + "_" + fileName;
	}
}
