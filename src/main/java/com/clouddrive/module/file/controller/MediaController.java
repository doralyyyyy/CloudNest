package com.clouddrive.module.file.controller;

import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.model.Result;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.infrastructure.minio.MinioService;
import com.clouddrive.module.file.entity.StorageFile;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.service.StorageFileService;
import com.clouddrive.module.file.service.FileService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class MediaController {

	private final FileService fileService;
	private final StorageFileService storageFileService;
	private final MinioService minioService;

	@GetMapping("/{id}/download")
	public void download(@PathVariable Long id, HttpServletResponse response) throws IOException {
		UserFile file = fileService.getFileById(id);
		if (file == null || !file.getUserId().equals(UserContextHolder.getUserId()) || file.getStatus() == 0) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		StorageFile storageFile = storageFileService.getById(file.getStorageFileId());
		if (storageFile == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		response.setContentType("application/octet-stream");
		response.setHeader("Content-Disposition", "attachment; filename=\"" + file.getFileName() + "\"");
		try (InputStream inputStream = minioService.getObject(storageFile.getBucketName(), storageFile.getObjectName())) {
			inputStream.transferTo(response.getOutputStream());
		}
	}

	@GetMapping("/{id}/preview")
	public Result<String> preview(@PathVariable Long id) {
		UserFile file = fileService.getFileById(id);
		if (file == null || !file.getUserId().equals(UserContextHolder.getUserId()) || file.getStatus() == 0) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		StorageFile storageFile = storageFileService.getById(file.getStorageFileId());
		if (storageFile == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		return Result.success(minioService.presignedGetUrl(storageFile.getBucketName(), storageFile.getObjectName(), 3600));
	}
}
