package com.clouddrive.common.util;

import com.clouddrive.common.enums.FileCategory;
import java.util.Locale;

public final class FileTypeUtil {

	private FileTypeUtil() {
	}

	public static FileCategory categoryByFileName(String fileName) {
		String ext = extension(fileName);
		return categoryByExtension(ext);
	}

	public static FileCategory categoryByExtension(String extension) {
		String ext = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
		return switch (ext) {
			case "jpg", "jpeg", "png", "gif", "bmp", "webp", "heic" -> FileCategory.IMAGE;
			case "mp4", "mov", "avi", "mkv", "webm", "flv" -> FileCategory.VIDEO;
			case "mp3", "wav", "flac", "aac", "ogg" -> FileCategory.AUDIO;
			case "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp" -> FileCategory.DOCUMENT;
			case "zip", "rar", "7z", "tar", "gz", "bz2" -> FileCategory.ARCHIVE;
			case "txt", "md", "csv", "log", "json", "xml", "yaml", "yml" -> FileCategory.TEXT;
			default -> FileCategory.OTHER;
		};
	}

	public static String extension(String fileName) {
		if (fileName == null || fileName.isBlank()) {
			return "";
		}
		int index = fileName.lastIndexOf('.');
		if (index < 0 || index == fileName.length() - 1) {
			return "";
		}
		return fileName.substring(index + 1);
	}
}
