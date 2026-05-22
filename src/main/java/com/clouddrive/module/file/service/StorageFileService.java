package com.clouddrive.module.file.service;

import com.clouddrive.module.file.entity.StorageFile;

public interface StorageFileService {

	StorageFile findByMd5AndSize(String md5, Long size);

	StorageFile getById(Long id);

	StorageFile createOrIncrease(String md5, Long size, String fileType, String mimeType, String bucket, String objectName);

	void decreaseRefCount(Long storageFileId);
}
