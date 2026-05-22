package com.clouddrive.module.file.service;

import com.clouddrive.module.file.model.vo.FileDetailVO;
import com.clouddrive.module.file.model.vo.FileItemVO;
import java.util.List;

public interface RecycleBinService {

	List<FileItemVO> list(Long userId);

	void restore(Long userId, Long id);

	void purge(Long userId, Long id);

	void clear(Long userId);

	void clearExpired(int keepDays);
}
