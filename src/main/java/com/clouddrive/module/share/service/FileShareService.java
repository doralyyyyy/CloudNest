package com.clouddrive.module.share.service;

import com.clouddrive.module.share.entity.FileShare;
import java.util.List;
import com.clouddrive.module.share.model.vo.PublicShareVO;

public interface FileShareService {

	FileShare createShare(Long userId, Long fileId, String extractCode, Integer expireDays);

	FileShare getByShareCode(String shareCode);

	List<FileShare> listMyShares(Long userId);

	void cancelShare(Long userId, Long shareId);

	void increaseViewCount(Long shareId);

	void increaseSaveCount(Long shareId);

	void increaseDownloadCount(Long shareId);

	PublicShareVO publicInfo(String shareCode);

	void verifyExtractCode(String shareCode, String extractCode);

	void saveToMyDrive(Long userId, String shareCode, String extractCode, Long targetParentId);

	String downloadUrl(String shareCode, String extractCode);

	void cleanupExpiredShares();
}
