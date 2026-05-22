package com.clouddrive.module.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.mapper.UserFileMapper;
import com.clouddrive.module.file.service.UserFileService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserFileServiceImpl implements UserFileService {

	private final UserFileMapper userFileMapper;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public UserFile save(UserFile userFile) {
		userFileMapper.insert(userFile);
		return userFile;
	}

	@Override
	public UserFile getById(Long id) {
		return userFileMapper.selectById(id);
	}

	@Override
	public List<UserFile> listByUserAndParent(Long userId, Long parentId) {
		return userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getUserId, userId)
			.eq(UserFile::getParentId, parentId)
			.eq(UserFile::getStatus, 1)
			.orderByDesc(UserFile::getIsFolder)
			.orderByAsc(UserFile::getFileName));
	}

	@Override
	public List<UserFile> listRecycleBin(Long userId) {
		return userFileMapper.selectList(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getUserId, userId)
			.eq(UserFile::getStatus, 0)
			.orderByDesc(UserFile::getDeletedTime));
	}

	@Override
	public List<UserFile> listByIds(List<Long> ids) {
		return userFileMapper.selectBatchIds(ids);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void update(UserFile userFile) {
		userFileMapper.updateById(userFile);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void logicalDelete(Long userId, Long id) {
		UserFile file = userFileMapper.selectById(id);
		if (file != null && file.getUserId().equals(userId)) {
			file.setStatus(0);
			file.setDeletedTime(java.time.LocalDateTime.now());
			userFileMapper.updateById(file);
		}
	}

	@Override
	public long countByParentAndName(Long userId, Long parentId, String fileName) {
		return userFileMapper.selectCount(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getUserId, userId)
			.eq(UserFile::getParentId, parentId)
			.eq(UserFile::getFileName, fileName)
			.eq(UserFile::getStatus, 1));
	}

	@Override
	public long countByParentAndName(Long userId, Long parentId, String fileName, Long excludeId) {
		return userFileMapper.selectCount(new LambdaQueryWrapper<UserFile>()
			.eq(UserFile::getUserId, userId)
			.eq(UserFile::getParentId, parentId)
			.eq(UserFile::getFileName, fileName)
			.eq(UserFile::getStatus, 1)
			.ne(excludeId != null, UserFile::getId, excludeId));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteById(Long id) {
		userFileMapper.deleteById(id);
	}
}
