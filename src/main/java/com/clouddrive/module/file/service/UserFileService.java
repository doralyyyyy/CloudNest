package com.clouddrive.module.file.service;

import com.clouddrive.module.file.entity.UserFile;
import java.util.List;

public interface UserFileService {

	UserFile save(UserFile userFile);

	UserFile getById(Long id);

	List<UserFile> listByUserAndParent(Long userId, Long parentId);

	List<UserFile> listRecycleBin(Long userId);

	List<UserFile> listByIds(List<Long> ids);

	void update(UserFile userFile);

	void logicalDelete(Long userId, Long id);

	long countByParentAndName(Long userId, Long parentId, String fileName);

	long countByParentAndName(Long userId, Long parentId, String fileName, Long excludeId);

	void deleteById(Long id);
}
