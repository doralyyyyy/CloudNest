package com.clouddrive.module.share.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.util.FileTypeUtil;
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
		UserFile file = getActiveSharedFile(share);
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
		if (extractCode == null || !share.getExtractCode().equalsIgnoreCase(extractCode)) {
			throw new BusinessException(ErrorCode.EXTRACT_CODE_ERROR);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void saveToMyDrive(Long userId, String shareCode, String extractCode, Long targetParentId) {
		verifyExtractCode(shareCode, extractCode);
		FileShare share = getByShareCode(shareCode);
		UserFile source = getActiveSharedFile(share);
		validateTargetParent(userId, targetParentId);
		long totalSize = calculateTotalFileSize(source);
		userService.addUsedQuota(userId, totalSize);
		try {
			copyNodeRecursively(userId, source, targetParentId == null ? 0L : targetParentId);
		} catch (RuntimeException e) {
			userService.subtractUsedQuota(userId, totalSize);
			throw e;
		}
		increaseSaveCount(share.getId());
	}

	@Override
	public String downloadUrl(String shareCode, String extractCode) {
		verifyExtractCode(shareCode, extractCode);
		FileShare share = getByShareCode(shareCode);
		UserFile file = getActiveSharedFile(share);
		if (file.getIsFolder() != null && file.getIsFolder() == 1) {
			throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "folder share download uses zip endpoint");
		}
		if (file.getStorageFileId() == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		StorageFile storageFile = storageFileService.getById(file.getStorageFileId());
		if (storageFile == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		increaseDownloadCount(share.getId());
		return minioService.presignedGetUrl(storageFile.getBucketName(), storageFile.getObjectName(), 3600);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cleanupExpiredShares() {
		List<FileShare> expiredShares = fileShareMapper.selectList(new LambdaQueryWrapper<FileShare>()
			.eq(FileShare::getStatus, 1)
			.isNotNull(FileShare::getExpireTime)
			.lt(FileShare::getExpireTime, LocalDateTime.now()));
		for (FileShare share : expiredShares) {
			share.setStatus(0);
			fileShareMapper.updateById(share);
		}
	}

	private UserFile getActiveSharedFile(FileShare share) {
		UserFile file = fileService.getFileById(share.getFileId());
		if (file == null || file.getStatus() == null || file.getStatus() == 0) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		return file;
	}

	private void validateTargetParent(Long userId, Long targetParentId) {
		if (targetParentId == null || targetParentId == 0) {
			return;
		}
		UserFile parent = userFileService.getById(targetParentId);
		if (parent == null || !parent.getUserId().equals(userId) || parent.getStatus() == 0 || parent.getIsFolder() == null || parent.getIsFolder() != 1) {
			throw new BusinessException(ErrorCode.FOLDER_NOT_FOUND);
		}
	}

	private long calculateTotalFileSize(UserFile source) {
		if (source.getIsFolder() == null || source.getIsFolder() == 0) {
			return source.getFileSize() == null ? 0L : source.getFileSize();
		}
		return listActiveChildren(source).stream().mapToLong(this::calculateTotalFileSize).sum();
	}

	private UserFile copyNodeRecursively(Long targetUserId, UserFile source, Long targetParentId) {
		UserFile copied = copyMetadata(targetUserId, source, targetParentId);
		userFileService.save(copied);
		if (source.getIsFolder() != null && source.getIsFolder() == 1) {
			for (UserFile child : listActiveChildren(source)) {
				copyNodeRecursively(targetUserId, child, copied.getId());
			}
		} else if (source.getStorageFileId() != null) {
			StorageFile storageFile = storageFileService.getById(source.getStorageFileId());
			if (storageFile == null) {
				throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
			}
			storageFileService.createOrIncrease(storageFile.getFileMd5(), storageFile.getFileSize(), storageFile.getFileType(), storageFile.getMimeType(), storageFile.getBucketName(), storageFile.getObjectName());
		}
		return copied;
	}

	private UserFile copyMetadata(Long targetUserId, UserFile source, Long targetParentId) {
		UserFile copied = new UserFile();
		copied.setUserId(targetUserId);
		copied.setParentId(targetParentId == null ? 0L : targetParentId);
		copied.setStorageFileId(source.getStorageFileId());
		copied.setFileName(buildAvailableName(targetUserId, copied.getParentId(), source.getFileName(), source.getIsFolder()));
		copied.setFileExt(source.getFileExt());
		copied.setFileSize(source.getFileSize() == null ? 0L : source.getFileSize());
		copied.setFileCategory(source.getFileCategory() == null ? FileTypeUtil.categoryByFileName(source.getFileName()).name() : source.getFileCategory());
		copied.setIsFolder(source.getIsFolder());
		copied.setStatus(1);
		return copied;
	}

	private List<UserFile> listActiveChildren(UserFile folder) {
		return userFileService.listByUserAndParent(folder.getUserId(), folder.getId()).stream()
			.filter(item -> item.getStatus() != null && item.getStatus() == 1)
			.toList();
	}

	private String buildAvailableName(Long userId, Long parentId, String originalName, Integer isFolder) {
		if (userFileService.countByParentAndName(userId, parentId, originalName) == 0) {
			return originalName;
		}
		String base = originalName;
		String ext = "";
		if (isFolder == null || isFolder == 0) {
			int index = originalName.lastIndexOf('.');
			if (index > 0) {
				base = originalName.substring(0, index);
				ext = originalName.substring(index);
			}
		}
		for (int i = 1; i < 10_000; i++) {
			String candidate = base + " (" + i + ")" + ext;
			if (userFileService.countByParentAndName(userId, parentId, candidate) == 0) {
				return candidate;
			}
		}
		throw new BusinessException(ErrorCode.DUPLICATE_FILE_NAME);
	}

	private String randomCode() {
		return UUID.randomUUID().toString().substring(0, 4).toUpperCase();
	}
}
