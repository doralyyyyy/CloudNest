package com.clouddrive.module.file.service.impl;

import com.clouddrive.common.constant.AppConstants;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.util.FileTypeUtil;
import com.clouddrive.common.util.Md5Util;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.LocalDateTime;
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
		validateParentFolder(userId, parentId);
		validateQuota(userId, size);
		ensureUniqueFileName(userId, parentId, sanitizedName, null);
		String actualMd5 = calculateMd5(file);
		if (!actualMd5.equalsIgnoreCase(fileMd5)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "file md5 mismatch");
		}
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
		validateParentFolder(userId, request.getParentId());
		StorageFile storageFile = storageFileService.findByMd5AndSize(request.getFileMd5(), request.getFileSize());
		if (storageFile == null) {
			return false;
		}
		return !hasDuplicateName(userId, request.getParentId(), SafeFileNameUtil.sanitize(request.getFileName()), null);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void instantUpload(Long userId, InstantUploadCheckRequest request) {
		validateParentFolder(userId, request.getParentId());
		StorageFile storageFile = storageFileService.findByMd5AndSize(request.getFileMd5(), request.getFileSize());
		if (storageFile == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		String sanitizedName = SafeFileNameUtil.sanitize(request.getFileName());
		ensureUniqueFileName(userId, request.getParentId(), sanitizedName, null);
		validateQuota(userId, request.getFileSize());
		saveUserFile(userId, request.getParentId(), storageFile, sanitizedName, request.getFileSize());
		userService.addUsedQuota(userId, request.getFileSize());
		storageFileService.createOrIncrease(storageFile.getFileMd5(), storageFile.getFileSize(), storageFile.getFileType(), storageFile.getMimeType(), storageFile.getBucketName(), storageFile.getObjectName());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public UploadInitVO initChunkUpload(Long userId, ChunkInitRequest request) {
		validateParentFolder(userId, request.getParentId());
		String sanitizedName = SafeFileNameUtil.sanitize(request.getFileName());
		ensureUniqueFileName(userId, request.getParentId(), sanitizedName, null);
		validateQuota(userId, request.getFileSize());
		StorageFile storageFile = storageFileService.findByMd5AndSize(request.getFileMd5(), request.getFileSize());
		if (storageFile != null) {
			saveUserFile(userId, request.getParentId(), storageFile, sanitizedName, request.getFileSize());
			userService.addUsedQuota(userId, request.getFileSize());
			storageFileService.createOrIncrease(storageFile.getFileMd5(), storageFile.getFileSize(), storageFile.getFileType(), storageFile.getMimeType(), storageFile.getBucketName(), storageFile.getObjectName());
			return new UploadInitVO(null, List.of(), true);
		}
		String uploadId = UUID.randomUUID().toString().replace("-", "");
		int totalChunks = (int) Math.ceil((double) request.getFileSize() / request.getChunkSize());
		UploadTask task = new UploadTask();
		task.setUploadId(uploadId);
		task.setUserId(userId);
		task.setParentId(request.getParentId());
		task.setFileName(sanitizedName);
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
		if (!uploadTaskService.getUploadedChunks(uploadId).contains(String.valueOf(chunkIndex))) {
			try {
				Path temp = Files.createTempFile("chunk-", ".part");
				chunkFile.transferTo(temp);
				uploadTaskService.saveChunkFile(uploadId, chunkIndex, temp);
			} catch (IOException e) {
				throw new IllegalStateException("Failed to store chunk", e);
			}
			uploadTaskService.cacheUploadedChunk(uploadId, String.valueOf(chunkIndex));
		}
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
			Path merged = null;
			try {
				merged = mergeChunkFiles(uploadId, task.getTotalChunks());
				String md5 = Md5Util.md5(merged);
				if (!md5.equalsIgnoreCase(task.getFileMd5())) {
					throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "merged file md5 mismatch");
				}
				try (InputStream inputStream = Files.newInputStream(merged)) {
					minioService.putObject(AppConstants.DEFAULT_BUCKET, objectName, inputStream, task.getFileSize(), "application/octet-stream");
				}
			} catch (IOException e) {
				throw new IllegalStateException("Failed to merge chunks", e);
			} finally {
				if (merged != null) {
					try {
						Files.deleteIfExists(merged);
					} catch (IOException ignored) {
					}
				}
			}
			storageFile = storageFileService.createOrIncrease(task.getFileMd5(), task.getFileSize(), FileTypeUtil.categoryByFileName(task.getFileName()).name(), "application/octet-stream", AppConstants.DEFAULT_BUCKET, objectName);
		} else {
			storageFile = storageFileService.createOrIncrease(storageFile.getFileMd5(), storageFile.getFileSize(), storageFile.getFileType(), storageFile.getMimeType(), storageFile.getBucketName(), storageFile.getObjectName());
		}
		saveUserFile(userId, task.getParentId(), storageFile, task.getFileName(), task.getFileSize());
		userService.addUsedQuota(userId, task.getFileSize());
		uploadTaskService.deleteByUploadId(uploadId);
		uploadTaskService.deleteAllChunkFiles(uploadId);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancelUpload(Long userId, String uploadId) {
		UploadTask task = uploadTaskService.getByUploadId(uploadId);
		if (task != null && task.getUserId().equals(userId)) {
			uploadTaskService.deleteByUploadId(uploadId);
			uploadTaskService.deleteAllChunkFiles(uploadId);
		}
	}

	private void validateQuota(Long userId, Long size) {
		var user = userService.getById(userId);
		if (user == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}
		if (user.getTotalQuota() - user.getUsedQuota() < size) {
			throw new BusinessException(ErrorCode.QUOTA_NOT_ENOUGH);
		}
	}

	private boolean hasDuplicateName(Long userId, Long parentId, String fileName, Long excludeId) {
		return userFileService.countByParentAndName(userId, parentId, fileName, excludeId) > 0;
	}

	private void ensureUniqueFileName(Long userId, Long parentId, String fileName, Long excludeId) {
		if (hasDuplicateName(userId, parentId, fileName, excludeId)) {
			throw new BusinessException(ErrorCode.DUPLICATE_FILE_NAME);
		}
	}

	private void validateParentFolder(Long userId, Long parentId) {
		if (parentId == null || parentId == 0) {
			return;
		}
		UserFile parent = userFileService.getById(parentId);
		if (parent == null || !parent.getUserId().equals(userId) || parent.getStatus() == 0 || parent.getIsFolder() == null || parent.getIsFolder() != 1) {
			throw new BusinessException(ErrorCode.FOLDER_NOT_FOUND);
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
		java.time.LocalDate now = java.time.LocalDate.now();
		return "files/" + now.getYear() + "/" + String.format("%02d", now.getMonthValue()) + "/" + String.format("%02d", now.getDayOfMonth()) + "/" + UUID.randomUUID() + "_" + fileName;
	}

	private Path mergeChunkFiles(String uploadId, int totalChunks) throws IOException {
		Path merged = Files.createTempFile("merged-", ".bin");
		try (var output = Files.newOutputStream(merged, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
			for (int i = 0; i < totalChunks; i++) {
				Path chunk = uploadTaskService.getChunkFile(uploadId, i);
				if (chunk == null || !Files.exists(chunk)) {
					throw new BusinessException(ErrorCode.CHUNK_INCOMPLETE);
				}
				Files.copy(chunk, output);
			}
		}
		return merged;
	}

	private String calculateMd5(MultipartFile file) {
		try (InputStream inputStream = file.getInputStream()) {
			return Md5Util.md5(inputStream);
		} catch (IOException e) {
			throw new IllegalStateException("Failed to calculate file md5", e);
		}
	}
}
