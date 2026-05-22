package com.clouddrive.module.file.service;

import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.model.dto.CreateFolderRequest;
import com.clouddrive.module.file.model.vo.FolderTreeVO;
import java.util.List;

public interface FolderService {

	UserFile createFolder(Long userId, CreateFolderRequest request);

	void renameFolder(Long userId, Long folderId, String newName);

	void moveFolder(Long userId, Long folderId, Long targetParentId);

	List<FolderTreeVO> tree(Long userId, Long parentId);

	void deleteFolderToRecycleBin(Long userId, Long folderId);
}
