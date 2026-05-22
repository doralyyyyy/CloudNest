package com.clouddrive.module.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.module.file.entity.StorageFile;
import com.clouddrive.module.file.mapper.StorageFileMapper;
import com.clouddrive.module.file.service.StorageFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StorageFileServiceImpl implements StorageFileService {

	private final StorageFileMapper storageFileMapper;

	@Override
	public StorageFile findByMd5AndSize(String md5, Long size) {
		return storageFileMapper.selectOne(new LambdaQueryWrapper<StorageFile>()
			.eq(StorageFile::getFileMd5, md5)
			.eq(StorageFile::getFileSize, size));
	}

	@Override
	public StorageFile getById(Long id) {
		return storageFileMapper.selectById(id);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public StorageFile createOrIncrease(String md5, Long size, String fileType, String mimeType, String bucket, String objectName) {
		StorageFile existing = findByMd5AndSize(md5, size);
		if (existing != null) {
			existing.setRefCount(existing.getRefCount() + 1);
			storageFileMapper.updateById(existing);
			return existing;
		}
		StorageFile file = new StorageFile();
		file.setFileMd5(md5);
		file.setFileSize(size);
		file.setFileType(fileType);
		file.setMimeType(mimeType);
		file.setBucketName(bucket);
		file.setObjectName(objectName);
		file.setRefCount(1);
		storageFileMapper.insert(file);
		return file;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void decreaseRefCount(Long storageFileId) {
		StorageFile file = storageFileMapper.selectById(storageFileId);
		if (file == null) {
			return;
		}
		int refCount = file.getRefCount() - 1;
		if (refCount < 0) {
			throw new BusinessException(ErrorCode.INTERNAL_ERROR);
		}
		if (refCount == 0) {
			storageFileMapper.deleteById(storageFileId);
		} else {
			file.setRefCount(refCount);
			storageFileMapper.updateById(file);
		}
	}
}
