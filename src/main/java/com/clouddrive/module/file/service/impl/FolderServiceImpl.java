package com.clouddrive.module.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.util.SafeFileNameUtil;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.mapper.UserFileMapper;
import com.clouddrive.module.file.model.dto.CreateFolderRequest;
import com.clouddrive.module.file.model.vo.FolderTreeVO;
import com.clouddrive.module.file.service.FolderService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FolderServiceImpl implements FolderService {

	private final UserFileMapper userFileMapper;
	private final com.clouddrive.module.file.service.UserFileService userFileService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public UserFile createFolder(Long userId, CreateFolderRequest request) {
		validateParentFolder(userId, request.getParentId());
		ensureUniqueName(userId, request.getParentId(), request.getFolderName());
		UserFile folder = new UserFile();
		folder.setUserId(userId);
		folder.setParentId(request.getParentId());
		folder.setFileName(SafeFileNameUtil.sanitize(request.getFolderName()));
		folder.setFileExt(null);
		folder.setFileSize(0L);
		folder.setFileCategory("FOLDER");
		folder.setIsFolder(1);
		folder.setStatus(1);
		userFileMapper.insert(folder);
		return folder;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void renameFolder(Long userId, Long folderId, String newName) {
		UserFile folder = ensureFolder(userId, folderId);
		ensureUniqueName(userId, folder.getParentId(), newName);
		folder.setFileName(SafeFileNameUtil.sanitize(newName));
		userFileMapper.updateById(folder);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void moveFolder(Long userId, Long folderId, Long targetParentId) {
		UserFile folder = ensureFolder(userId, folderId);
		validateParentFolder(userId, targetParentId);
		if (folderId.equals(targetParentId) || isDescendant(folderId, targetParentId)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "cannot move folder into itself or descendant");
		}
		ensureUniqueName(userId, targetParentId, folder.getFileName());
		folder.setParentId(targetParentId);
		userFileMapper.updateById(folder);
	}

	@Override
	public List<FolderTreeVO> tree(Long userId, Long parentId) {
		List<UserFile> folders = userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getUserId, userId)
			.eq(UserFile::getIsFolder, 1)
			.eq(UserFile::getStatus, 1));
		Map<Long, List<UserFile>> byParent = folders.stream().collect(Collectors.groupingBy(UserFile::getParentId));
		return buildTree(byParent, parentId);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteFolderToRecycleBin(Long userId, Long folderId) {
		UserFile folder = ensureFolder(userId, folderId);
		deleteRecursively(userId, folderId);
	}

	private void deleteRecursively(Long userId, Long folderId) {
		List<UserFile> children = userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getUserId, userId)
			.eq(UserFile::getParentId, folderId)
			.eq(UserFile::getStatus, 1));
		for (UserFile child : children) {
			if (child.getIsFolder() != null && child.getIsFolder() == 1) {
				deleteRecursively(userId, child.getId());
			} else {
				child.setStatus(0);
				child.setDeletedTime(LocalDateTime.now());
				userFileMapper.updateById(child);
			}
		}
		UserFile folder = userFileMapper.selectById(folderId);
		folder.setStatus(0);
		folder.setDeletedTime(LocalDateTime.now());
		userFileMapper.updateById(folder);
	}

	private List<FolderTreeVO> buildTree(Map<Long, List<UserFile>> byParent, Long parentId) {
		List<UserFile> children = byParent.getOrDefault(parentId, List.of());
		List<FolderTreeVO> result = new ArrayList<>();
		for (UserFile child : children) {
			FolderTreeVO vo = new FolderTreeVO();
			vo.setId(child.getId());
			vo.setParentId(child.getParentId());
			vo.setFileName(child.getFileName());
			vo.setIsFolder(child.getIsFolder());
			vo.setStatus(child.getStatus());
			vo.setCreateTime(child.getCreateTime());
			vo.setChildren(buildTree(byParent, child.getId()));
			result.add(vo);
		}
		result.sort(Comparator.comparing(FolderTreeVO::getFileName, String.CASE_INSENSITIVE_ORDER));
		return result;
	}

	private UserFile ensureFolder(Long userId, Long folderId) {
		UserFile folder = userFileMapper.selectById(folderId);
		if (folder == null || !folder.getUserId().equals(userId) || folder.getStatus() == 0 || folder.getIsFolder() == null || folder.getIsFolder() != 1) {
			throw new BusinessException(ErrorCode.FOLDER_NOT_FOUND);
		}
		return folder;
	}

	private void validateParentFolder(Long userId, Long parentId) {
		if (parentId == null || parentId == 0) {
			return;
		}
		ensureFolder(userId, parentId);
	}

	private void ensureUniqueName(Long userId, Long parentId, String name) {
		String sanitized = SafeFileNameUtil.sanitize(name);
		if (userFileService.countByParentAndName(userId, parentId, sanitized) > 0) {
			throw new BusinessException(ErrorCode.DUPLICATE_FILE_NAME);
		}
	}

	private boolean isDescendant(Long folderId, Long targetParentId) {
		if (targetParentId == null || targetParentId == 0) {
			return false;
		}
		if (folderId.equals(targetParentId)) {
			return true;
		}
		UserFile parent = userFileMapper.selectById(targetParentId);
		if (parent == null || parent.getParentId() == null || parent.getParentId() == 0) {
			return false;
		}
		return isDescendant(folderId, parent.getParentId());
	}
}
