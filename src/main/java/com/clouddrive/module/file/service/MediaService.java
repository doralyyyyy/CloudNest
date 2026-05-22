package com.clouddrive.module.file.service;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

public interface MediaService {

	void download(Long userId, Long fileId, HttpServletResponse response) throws IOException;

	void downloadBatch(Long userId, List<Long> fileIds, HttpServletResponse response) throws IOException;

	String preview(Long userId, Long fileId);

	String shareDownloadUrl(String shareCode, String extractCode);

	void shareDownloadZip(String shareCode, String extractCode, HttpServletResponse response) throws IOException;
}
