package com.clouddrive.module.file.service.impl;

import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.infrastructure.minio.MinioService;
import com.clouddrive.module.file.entity.StorageFile;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.model.vo.FileItemVO;
import com.clouddrive.module.file.service.RecycleBinService;
import com.clouddrive.module.file.service.StorageFileService;
import com.clouddrive.module.file.service.UserFileService;
import com.clouddrive.module.user.service.UserService;
import com.clouddrive.module.file.mapper.UserFileMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecycleBinServiceImpl implements RecycleBinService {

	private final UserFileService userFileService;
	private final UserFileMapper userFileMapper;
	private final StorageFileService storageFileService;
	private final UserService userService;
	private final MinioService minioService;

	@Override
	public List<FileItemVO> list(Long userId) {
		return userFileService.listRecycleBin(userId).stream().map(this::toVO).toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void restore(Long userId, Long id) {
		restoreRecursively(userId, id);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void purge(Long userId, Long id) {
		purgeRecursively(userId, id);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void clear(Long userId) {
		List<UserFile> deleted = userFileService.listRecycleBin(userId);
		Set<Long> deletedIds = new HashSet<>(deleted.stream().map(UserFile::getId).toList());
		for (UserFile file : deleted) {
			if (file.getParentId() == null || file.getParentId() == 0 || !deletedIds.contains(file.getParentId())) {
				purgeRecursively(userId, file.getId());
			}
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void clearExpired(int keepDays) {
		LocalDateTime cutoff = LocalDateTime.now().minusDays(keepDays);
		List<UserFile> expired = userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getStatus, 0)
			.le(UserFile::getDeletedTime, cutoff));
		Set<Long> expiredIds = new HashSet<>(expired.stream().map(UserFile::getId).toList());
		for (UserFile file : expired) {
			if (file.getParentId() == null || file.getParentId() == 0 || !expiredIds.contains(file.getParentId())) {
				purgeRecursively(file.getUserId(), file.getId());
			}
		}
	}

	private void restoreRecursively(Long userId, Long id) {
		UserFile file = userFileService.getById(id);
		if (file == null || !file.getUserId().equals(userId)) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		file.setStatus(1);
		file.setDeletedTime(null);
		userFileService.update(file);
		if (file.getIsFolder() != null && file.getIsFolder() == 1) {
			for (UserFile child : userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
					.eq(UserFile::getUserId, userId)
					.eq(UserFile::getParentId, id)
					.eq(UserFile::getStatus, 0))) {
				restoreRecursively(userId, child.getId());
			}
		}
	}

	private void purgeRecursively(Long userId, Long id) {
		UserFile file = userFileService.getById(id);
		if (file == null || !file.getUserId().equals(userId)) {
			return;
		}
		if (file.getIsFolder() != null && file.getIsFolder() == 1) {
			for (UserFile child : userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
					.eq(UserFile::getUserId, userId)
					.eq(UserFile::getParentId, id)
					.eq(UserFile::getStatus, 0))) {
				purgeRecursively(userId, child.getId());
			}
		}
		if (file.getStorageFileId() != null) {
			StorageFile storageFile = storageFileService.getById(file.getStorageFileId());
			if (storageFile != null) {
				if (storageFile.getRefCount() <= 1) {
					minioService.removeObject(storageFile.getBucketName(), storageFile.getObjectName());
					storageFileService.decreaseRefCount(storageFile.getId());
				} else {
					storageFileService.decreaseRefCount(storageFile.getId());
				}
				userService.subtractUsedQuota(userId, file.getFileSize());
			}
		}
		userFileService.deleteById(file.getId());
	}

	private FileItemVO toVO(UserFile file) {
		FileItemVO vo = new FileItemVO();
		vo.setId(file.getId());
		vo.setParentId(file.getParentId());
		vo.setFileName(file.getFileName());
		vo.setFileExt(file.getFileExt());
		vo.setFileSize(file.getFileSize());
		vo.setFileCategory(file.getFileCategory());
		vo.setIsFolder(file.getIsFolder());
		vo.setStatus(file.getStatus());
		vo.setCreateTime(file.getCreateTime());
		vo.setUpdateTime(file.getUpdateTime());
		return vo;
	}
}
