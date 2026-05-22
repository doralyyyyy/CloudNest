package com.clouddrive.module.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.util.SafeFileNameUtil;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.mapper.UserFileMapper;
import com.clouddrive.module.file.model.vo.FileDetailVO;
import com.clouddrive.module.file.model.vo.FileItemVO;
import com.clouddrive.module.file.service.FileService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

	private final UserFileMapper userFileMapper;
	private final com.clouddrive.module.file.service.UserFileService userFileService;

	@Override
	public List<FileItemVO> listFiles(Long userId, Long parentId) {
		return userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getUserId, userId)
			.eq(UserFile::getParentId, parentId)
			.eq(UserFile::getStatus, 1))
			.stream().map(this::toItemVO).toList();
	}

	@Override
	public List<FileItemVO> search(Long userId, Long parentId, String keyword, String category, String sortBy, String order, Integer pageNo, Integer pageSize) {
		List<UserFile> files = userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getUserId, userId)
			.eq(UserFile::getStatus, 1)
			.eq(parentId != null, UserFile::getParentId, parentId));
		return files.stream()
			.filter(file -> keyword == null || keyword.isBlank() || file.getFileName().toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT)))
			.filter(file -> category == null || category.isBlank() || Objects.equals(file.getFileCategory(), category.toUpperCase(Locale.ROOT)))
			.sorted(buildComparator(sortBy, order))
			.skip(Math.max(0, (long) (pageNo == null ? 1 : pageNo) - 1) * (pageSize == null ? 20 : pageSize))
			.limit(pageSize == null ? 20 : pageSize)
			.map(this::toItemVO)
			.toList();
	}

	@Override
	public FileDetailVO detail(Long userId, Long fileId) {
		UserFile file = ensureOwnedFile(userId, fileId);
		return toDetailVO(file);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void rename(Long userId, Long fileId, String newName) {
		UserFile file = ensureOwnedFile(userId, fileId);
		String safeName = SafeFileNameUtil.sanitize(newName);
		if (userFileService.countByParentAndName(userId, file.getParentId(), safeName, file.getId()) > 0) {
			throw new BusinessException(ErrorCode.DUPLICATE_FILE_NAME);
		}
		file.setFileName(safeName);
		userFileMapper.updateById(file);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void move(Long userId, Long fileId, Long targetParentId) {
		UserFile file = ensureOwnedFile(userId, fileId);
		if (Objects.equals(file.getId(), targetParentId)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "cannot move into self");
		}
		if (targetParentId != null && targetParentId != 0) {
			UserFile parent = ensureOwnedFile(userId, targetParentId);
			if (parent.getIsFolder() == null || parent.getIsFolder() != 1) {
				throw new BusinessException(ErrorCode.FOLDER_NOT_FOUND);
			}
		}
		if (userFileService.countByParentAndName(userId, targetParentId, file.getFileName(), file.getId()) > 0) {
			throw new BusinessException(ErrorCode.DUPLICATE_FILE_NAME);
		}
		file.setParentId(targetParentId);
		userFileMapper.updateById(file);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteToRecycleBin(Long userId, Long fileId) {
		UserFile file = ensureOwnedFile(userId, fileId);
		file.setStatus(0);
		file.setDeletedTime(LocalDateTime.now());
		userFileMapper.updateById(file);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void batchDeleteToRecycleBin(Long userId, List<Long> fileIds) {
		for (Long id : fileIds) {
			deleteToRecycleBin(userId, id);
		}
	}

	@Override
	public UserFile getFileById(Long id) {
		return userFileMapper.selectById(id);
	}

	private Comparator<UserFile> buildComparator(String sortBy, String order) {
		Comparator<UserFile> comparator = switch (sortBy == null ? "time" : sortBy.toLowerCase(Locale.ROOT)) {
			case "name" -> Comparator.comparing(UserFile::getFileName, String.CASE_INSENSITIVE_ORDER);
			case "size" -> Comparator.comparing(UserFile::getFileSize);
			default -> Comparator.comparing(UserFile::getCreateTime);
		};
		if ("desc".equalsIgnoreCase(order)) {
			comparator = comparator.reversed();
		}
		return comparator.thenComparing(UserFile::getIsFolder, Comparator.reverseOrder());
	}

	private UserFile ensureOwnedFile(Long userId, Long fileId) {
		UserFile file = userFileMapper.selectById(fileId);
		if (file == null || !file.getUserId().equals(userId) || file.getStatus() == 0) {
			throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
		}
		return file;
	}

	private FileItemVO toItemVO(UserFile file) {
		FileItemVO vo = new FileItemVO();
		vo.setId(file.getId());
		vo.setParentId(file.getParentId());
		vo.setFileName(file.getFileName());
		vo.setFileExt(file.getFileExt());
		vo.setFileSize(file.getFileSize());
		vo.setFileCategory(file.getFileCategory());
		vo.setIsFolder(file.getIsFolder());
		vo.setStatus(file.getStatus());
		vo.setCreateTime(file.getCreateTime());
		vo.setUpdateTime(file.getUpdateTime());
		return vo;
	}

	private FileDetailVO toDetailVO(UserFile file) {
		FileDetailVO vo = new FileDetailVO();
		vo.setId(file.getId());
		vo.setUserId(file.getUserId());
		vo.setParentId(file.getParentId());
		vo.setStorageFileId(file.getStorageFileId());
		vo.setFileName(file.getFileName());
		vo.setFileExt(file.getFileExt());
		vo.setFileSize(file.getFileSize());
		vo.setFileCategory(file.getFileCategory());
		vo.setIsFolder(file.getIsFolder());
		vo.setStatus(file.getStatus());
		vo.setDeletedTime(file.getDeletedTime());
		vo.setCreateTime(file.getCreateTime());
		vo.setUpdateTime(file.getUpdateTime());
		return vo;
	}
}
