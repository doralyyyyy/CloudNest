package com.clouddrive.module.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.infrastructure.redis.RedisKeys;
import com.clouddrive.infrastructure.redis.RedisService;
import com.clouddrive.module.file.entity.UploadTask;
import com.clouddrive.module.file.mapper.UploadTaskMapper;
import com.clouddrive.module.file.service.UploadTaskService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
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
	public List<UploadTask> listExpiredTasks(LocalDateTime now) {
		return uploadTaskMapper.selectList(new LambdaQueryWrapper<UploadTask>()
			.le(UploadTask::getExpireTime, now));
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

	@Override
	public void saveChunkFile(String uploadId, Integer chunkIndex, Path chunkPath) {
		Path target = resolveChunkPath(uploadId, chunkIndex);
		try {
			Files.createDirectories(target.getParent());
			Files.move(chunkPath, target, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			throw new IllegalStateException("Failed to persist chunk file", e);
		}
	}

	@Override
	public Path getChunkFile(String uploadId, Integer chunkIndex) {
		Path target = resolveChunkPath(uploadId, chunkIndex);
		return Files.exists(target) ? target : null;
	}

	@Override
	public void deleteChunkFile(String uploadId, Integer chunkIndex) {
		try {
			Files.deleteIfExists(resolveChunkPath(uploadId, chunkIndex));
		} catch (IOException e) {
			throw new IllegalStateException("Failed to delete chunk file", e);
		}
	}

	@Override
	public void deleteAllChunkFiles(String uploadId) {
		Path dir = resolveUploadDir(uploadId);
		if (!Files.exists(dir)) {
			return;
		}
		try (var paths = Files.walk(dir)) {
			paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
				try {
					Files.deleteIfExists(path);
				} catch (IOException e) {
					throw new IllegalStateException("Failed to delete chunk directory", e);
				}
			});
		} catch (IOException e) {
			throw new IllegalStateException("Failed to clean chunk directory", e);
		}
	}

	private Path resolveUploadDir(String uploadId) {
		return Path.of(System.getProperty("java.io.tmpdir"), "cloud-drive", "chunks", uploadId);
	}

	private Path resolveChunkPath(String uploadId, Integer chunkIndex) {
		return resolveUploadDir(uploadId).resolve(String.valueOf(chunkIndex) + ".part");
	}
}
