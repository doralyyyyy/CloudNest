package com.clouddrive.module.share.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.entity.StorageFile;
import com.clouddrive.module.file.service.FileService;
import com.clouddrive.module.file.service.StorageFileService;
import com.clouddrive.module.file.service.UserFileService;
import com.clouddrive.module.user.service.UserService;
import com.clouddrive.infrastructure.minio.MinioService;
import com.clouddrive.module.share.entity.FileShare;
import com.clouddrive.module.share.mapper.FileShareMapper;
import com.clouddrive.module.share.model.vo.PublicShareVO;
import com.clouddrive.module.share.service.FileShareService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FileShareServiceImpl implements FileShareService {

	private final FileShareMapper fileShareMapper;
	private final FileService fileService;
	private final UserFileService userFileService;
	private final StorageFileService storageFileService;
	private final UserService userService;
	private final MinioService minioService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public FileShare createShare(Long userId, Long fileId, String extractCode, Integer expireDays) {
		UserFile file = fileService.getFileById(fileId);
		if (file == null || !file.getUserId().equals(userId) || file.getStatus() == 0) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		FileShare share = new FileShare();
		share.setUserId(userId);
		share.setFileId(fileId);
		share.setShareCode(UUID.randomUUID().toString().replace("-", ""));
		share.setExtractCode(extractCode == null || extractCode.isBlank() ? randomCode() : extractCode);
		share.setStatus(1);
		share.setExpireTime(expireDays == null || expireDays <= 0 ? null : LocalDateTime.now().plusDays(expireDays));
		share.setViewCount(0);
		share.setSaveCount(0);
		share.setDownloadCount(0);
		fileShareMapper.insert(share);
		return share;
	}

	@Override
	public FileShare getByShareCode(String shareCode) {
		FileShare share = fileShareMapper.selectOne(new LambdaQueryWrapper<FileShare>().eq(FileShare::getShareCode, shareCode));
		if (share == null) {
			throw new BusinessException(ErrorCode.SHARE_NOT_FOUND);
		}
		if (share.getStatus() == null || share.getStatus() == 0) {
			throw new BusinessException(ErrorCode.SHARE_CANCELED);
		}
		if (share.getExpireTime() != null && share.getExpireTime().isBefore(LocalDateTime.now())) {
			throw new BusinessException(ErrorCode.SHARE_EXPIRED);
		}
		return share;
	}

	@Override
	public List<FileShare> listMyShares(Long userId) {
		return fileShareMapper.selectList(new LambdaQueryWrapper<FileShare>().eq(FileShare::getUserId, userId).orderByDesc(FileShare::getCreateTime));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancelShare(Long userId, Long shareId) {
		FileShare share = fileShareMapper.selectById(shareId);
		if (share == null || !share.getUserId().equals(userId)) {
			throw new BusinessException(ErrorCode.SHARE_NOT_FOUND);
		}
		share.setStatus(0);
		fileShareMapper.updateById(share);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void increaseViewCount(Long shareId) {
		FileShare share = fileShareMapper.selectById(shareId);
		if (share != null) {
			share.setViewCount(share.getViewCount() + 1);
			fileShareMapper.updateById(share);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void increaseSaveCount(Long shareId) {
		FileShare share = fileShareMapper.selectById(shareId);
		if (share != null) {
			share.setSaveCount(share.getSaveCount() + 1);
			fileShareMapper.updateById(share);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void increaseDownloadCount(Long shareId) {
		FileShare share = fileShareMapper.selectById(shareId);
		if (share != null) {
			share.setDownloadCount(share.getDownloadCount() + 1);
			fileShareMapper.updateById(share);
		}
	}

	@Override
	public PublicShareVO publicInfo(String shareCode) {
		FileShare share = getByShareCode(shareCode);
		UserFile file = fileService.getFileById(share.getFileId());
		PublicShareVO vo = new PublicShareVO();
		vo.setShareCode(share.getShareCode());
		vo.setFileName(file == null ? null : file.getFileName());
		vo.setFileId(share.getFileId());
		vo.setFileSize(file == null ? null : file.getFileSize());
		vo.setStatus(share.getStatus());
		vo.setExpireTime(share.getExpireTime());
		vo.setViewCount(share.getViewCount());
		vo.setSaveCount(share.getSaveCount());
		vo.setDownloadCount(share.getDownloadCount());
		increaseViewCount(share.getId());
		return vo;
	}

	@Override
	public void verifyExtractCode(String shareCode, String extractCode) {
		FileShare share = getByShareCode(shareCode);
		if (!share.getExtractCode().equalsIgnoreCase(extractCode)) {
			throw new BusinessException(ErrorCode.EXTRACT_CODE_ERROR);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void saveToMyDrive(Long userId, String shareCode, String extractCode) {
		verifyExtractCode(shareCode, extractCode);
		FileShare share = getByShareCode(shareCode);
		UserFile source = fileService.getFileById(share.getFileId());
		if (source == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		userService.addUsedQuota(userId, source.getFileSize());
		FileShare current = fileShareMapper.selectById(share.getId());
		current.setSaveCount(current.getSaveCount() + 1);
		fileShareMapper.updateById(current);
	}

	@Override
	public String downloadUrl(String shareCode, String extractCode) {
		verifyExtractCode(shareCode, extractCode);
		FileShare share = getByShareCode(shareCode);
		UserFile file = fileService.getFileById(share.getFileId());
		if (file == null || file.getStorageFileId() == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		StorageFile storageFile = storageFileService.getById(file.getStorageFileId());
		if (storageFile == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		increaseDownloadCount(share.getId());
		return minioService.presignedGetUrl(storageFile.getBucketName(), storageFile.getObjectName(), 3600);
	}

	private String randomCode() {
		return UUID.randomUUID().toString().substring(0, 4).toUpperCase();
	}
}
