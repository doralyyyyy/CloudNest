package com.clouddrive.module.file.service.impl;

import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.infrastructure.minio.MinioService;
import com.clouddrive.module.file.entity.StorageFile;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.service.MediaService;
import com.clouddrive.module.file.service.StorageFileService;
import com.clouddrive.module.file.service.UserFileService;
import com.clouddrive.module.share.entity.FileShare;
import com.clouddrive.module.share.service.FileShareService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MediaServiceImpl implements MediaService {

	private static final Set<String> TEXT_EXTENSIONS = Set.of("txt", "md", "csv", "log", "json", "xml", "yaml", "yml");

	private final UserFileService userFileService;
	private final StorageFileService storageFileService;
	private final MinioService minioService;
	private final FileShareService fileShareService;

	@Override
	public void download(Long userId, Long fileId, HttpServletResponse response) throws IOException {
		UserFile file = requireOwnedActiveFile(userId, fileId);
		if (file.getIsFolder() != null && file.getIsFolder() == 1) {
			writeZip(List.of(file), response, file.getFileName() + ".zip");
			return;
		}
		writeSingleFile(file, response);
	}

	@Override
	public void downloadBatch(Long userId, List<Long> fileIds, HttpServletResponse response) throws IOException {
		if (fileIds == null || fileIds.isEmpty()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST);
		}
		List<UserFile> roots = fileIds.stream().map(id -> requireOwnedActiveFile(userId, id)).toList();
		writeZip(roots, response, "cloud-drive-files.zip");
	}

	@Override
	public String preview(Long userId, Long fileId) {
		UserFile file = requireOwnedActiveFile(userId, fileId);
		if (file.getIsFolder() != null && file.getIsFolder() == 1) {
			throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "folder cannot be previewed");
		}
		StorageFile storageFile = requireStorageFile(file);
		if (TEXT_EXTENSIONS.contains(file.getFileExt() == null ? "" : file.getFileExt().toLowerCase())) {
			try (InputStream inputStream = minioService.getObject(storageFile.getBucketName(), storageFile.getObjectName())) {
				return new String(inputStream.readNBytes(1024 * 1024), StandardCharsets.UTF_8);
			} catch (IOException e) {
				throw new IllegalStateException("Failed to read text preview", e);
			}
		}
		return minioService.presignedGetUrl(storageFile.getBucketName(), storageFile.getObjectName(), 3600);
	}

	@Override
	public String shareDownloadUrl(String shareCode, String extractCode) {
		return fileShareService.downloadUrl(shareCode, extractCode);
	}

	@Override
	public void shareDownloadZip(String shareCode, String extractCode, HttpServletResponse response) throws IOException {
		fileShareService.verifyExtractCode(shareCode, extractCode);
		FileShare share = fileShareService.getByShareCode(shareCode);
		UserFile root = userFileService.getById(share.getFileId());
		if (root == null || root.getStatus() == null || root.getStatus() == 0) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		writeZip(List.of(root), response, root.getFileName() + ".zip");
		fileShareService.increaseDownloadCount(share.getId());
	}

	private void writeSingleFile(UserFile file, HttpServletResponse response) throws IOException {
		StorageFile storageFile = requireStorageFile(file);
		response.setContentType(storageFile.getMimeType() == null ? "application/octet-stream" : storageFile.getMimeType());
		response.setHeader("Content-Disposition", contentDisposition(file.getFileName()));
		response.setContentLengthLong(file.getFileSize() == null ? 0L : file.getFileSize());
		try (InputStream inputStream = minioService.getObject(storageFile.getBucketName(), storageFile.getObjectName())) {
			inputStream.transferTo(response.getOutputStream());
		}
	}

	private void writeZip(List<UserFile> roots, HttpServletResponse response, String fileName) throws IOException {
		response.setContentType("application/zip");
		response.setHeader("Content-Disposition", contentDisposition(fileName));
		try (ZipOutputStream zipOutputStream = new ZipOutputStream(response.getOutputStream(), StandardCharsets.UTF_8)) {
			Set<String> usedEntries = new HashSet<>();
			for (UserFile root : roots) {
				appendZipEntry(root, root.getFileName(), zipOutputStream, usedEntries);
			}
		}
	}

	private void appendZipEntry(UserFile file, String entryName, ZipOutputStream zipOutputStream, Set<String> usedEntries) throws IOException {
		String safeEntryName = nextZipEntryName(entryName, usedEntries);
		if (file.getIsFolder() != null && file.getIsFolder() == 1) {
			String folderEntry = safeEntryName.endsWith("/") ? safeEntryName : safeEntryName + "/";
			zipOutputStream.putNextEntry(new ZipEntry(folderEntry));
			zipOutputStream.closeEntry();
			for (UserFile child : userFileService.listByUserAndParent(file.getUserId(), file.getId())) {
				if (child.getStatus() != null && child.getStatus() == 1) {
					appendZipEntry(child, folderEntry + child.getFileName(), zipOutputStream, usedEntries);
				}
			}
			return;
		}
		StorageFile storageFile = requireStorageFile(file);
		zipOutputStream.putNextEntry(new ZipEntry(safeEntryName));
		try (InputStream inputStream = minioService.getObject(storageFile.getBucketName(), storageFile.getObjectName())) {
			inputStream.transferTo(zipOutputStream);
		}
		zipOutputStream.closeEntry();
	}

	private String nextZipEntryName(String entryName, Set<String> usedEntries) {
		String normalized = entryName.replace('\\', '/');
		if (usedEntries.add(normalized)) {
			return normalized;
		}
		String base = normalized;
		String ext = "";
		int index = normalized.lastIndexOf('.');
		if (index > 0) {
			base = normalized.substring(0, index);
			ext = normalized.substring(index);
		}
		for (int i = 1; i < 10_000; i++) {
			String candidate = base + " (" + i + ")" + ext;
			if (usedEntries.add(candidate)) {
				return candidate;
			}
		}
		throw new BusinessException(ErrorCode.DUPLICATE_FILE_NAME);
	}

	private UserFile requireOwnedActiveFile(Long userId, Long fileId) {
		UserFile file = userFileService.getById(fileId);
		if (file == null || !file.getUserId().equals(userId) || file.getStatus() == null || file.getStatus() == 0) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		return file;
	}

	private StorageFile requireStorageFile(UserFile file) {
		if (file.getStorageFileId() == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		StorageFile storageFile = storageFileService.getById(file.getStorageFileId());
		if (storageFile == null) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		return storageFile;
	}

	private String contentDisposition(String fileName) {
		String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
		return "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded;
	}
}
