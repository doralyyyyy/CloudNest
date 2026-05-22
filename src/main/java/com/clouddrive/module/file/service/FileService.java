package com.clouddrive.module.file.service;

import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.model.vo.FileDetailVO;
import com.clouddrive.module.file.model.vo.FileItemVO;
import java.util.List;

public interface FileService {

	List<FileItemVO> listFiles(Long userId, Long parentId);

	List<FileItemVO> search(Long userId, Long parentId, String keyword, String category, String sortBy, String order, Integer pageNo, Integer pageSize);

	FileDetailVO detail(Long userId, Long fileId);

	void rename(Long userId, Long fileId, String newName);

	void move(Long userId, Long fileId, Long targetParentId);

	void deleteToRecycleBin(Long userId, Long fileId);

	void batchDeleteToRecycleBin(Long userId, List<Long> fileIds);

	UserFile getFileById(Long id);
}
