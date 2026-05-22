package com.clouddrive.module.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.infrastructure.redis.RedisKeys;
import com.clouddrive.infrastructure.redis.RedisService;
import com.clouddrive.module.file.entity.UploadTask;
import com.clouddrive.module.file.mapper.UploadTaskMapper;
import com.clouddrive.module.file.service.UploadTaskService;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UploadTaskServiceImpl implements UploadTaskService {

	private final UploadTaskMapper uploadTaskMapper;
	private final RedisService redisService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public UploadTask save(UploadTask task) {
		uploadTaskMapper.insert(task);
		return task;
	}

	@Override
	public UploadTask getByUploadId(String uploadId) {
		return uploadTaskMapper.selectOne(new LambdaQueryWrapper<UploadTask>().eq(UploadTask::getUploadId, uploadId));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void update(UploadTask task) {
		uploadTaskMapper.updateById(task);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteByUploadId(String uploadId) {
		UploadTask task = getByUploadId(uploadId);
		if (task != null) {
			uploadTaskMapper.deleteById(task.getId());
			redisService.delete(RedisKeys.UPLOAD_TASK + uploadId);
			redisService.delete(RedisKeys.UPLOAD_CHUNKS + uploadId);
		}
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<String> getUploadedChunks(String uploadId) {
		Set<Object> set = redisService.members(RedisKeys.UPLOAD_CHUNKS + uploadId);
		if (set == null) {
			return List.of();
		}
		return set.stream().map(String::valueOf).toList();
	}

	@Override
	public void cacheUploadedChunk(String uploadId, String chunkIndex) {
		redisService.addSet(RedisKeys.UPLOAD_CHUNKS + uploadId, chunkIndex);
	}
}
