package com.clouddrive.module.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import com.clouddrive.infrastructure.minio.MinioService;
import com.clouddrive.infrastructure.redis.RedisService;
import com.clouddrive.module.file.entity.StorageFile;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.mapper.StorageFileMapper;
import com.clouddrive.module.file.mapper.UserFileMapper;
import com.clouddrive.module.file.model.dto.ChunkInitRequest;
import com.clouddrive.module.file.model.dto.InstantUploadCheckRequest;
import com.clouddrive.module.file.model.vo.UploadInitVO;
import com.clouddrive.module.file.service.RecycleBinService;
import com.clouddrive.module.file.service.UploadService;
import com.clouddrive.module.share.entity.FileShare;
import com.clouddrive.module.share.service.FileShareService;
import com.clouddrive.module.user.entity.SysUser;
import com.clouddrive.module.user.mapper.SysUserMapper;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;

@SpringBootTest
class FileCoreServiceTest {

	@Autowired
	private UploadService uploadService;

	@Autowired
	private RecycleBinService recycleBinService;

	@Autowired
	private FileShareService fileShareService;

	@Autowired
	private UserFileMapper userFileMapper;

	@Autowired
	private StorageFileMapper storageFileMapper;

	@Autowired
	private SysUserMapper sysUserMapper;

	@MockBean
	private MinioService minioService;

	@MockBean
	private RedisService redisService;

	private Long ownerId;
	private Long targetId;

	@BeforeEach
	void setUp() {
		Map<String, Set<Object>> redisSets = new ConcurrentHashMap<>();
		doNothing().when(minioService).putObject(anyString(), anyString(), any(), anyLong(), anyString());
		when(minioService.presignedGetUrl(anyString(), anyString(), anyInt())).thenReturn("http://minio.local/presigned");
		when(minioService.getObject(anyString(), anyString())).thenReturn(new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)));
		when(redisService.members(anyString())).thenAnswer(invocation -> redisSets.getOrDefault(invocation.getArgument(0), Set.of()));
		doAnswer(invocation -> {
			redisSets.computeIfAbsent(invocation.getArgument(0), ignored -> new HashSet<>()).add(invocation.getArgument(1));
			return null;
		}).when(redisService).addSet(anyString(), any());
		doAnswer(invocation -> {
			redisSets.remove(invocation.getArgument(0));
			return null;
		}).when(redisService).delete(anyString());

		ownerId = createUser("owner-" + System.nanoTime(), 1024L * 1024L * 1024L);
		targetId = createUser("target-" + System.nanoTime(), 1024L * 1024L * 1024L);
	}

	@Test
	void instantUploadCreatesUserFileAndUpdatesQuota() {
		StorageFile storageFile = insertStorageFile("instant");
		InstantUploadCheckRequest request = new InstantUploadCheckRequest();
		request.setParentId(0L);
		request.setFileName("instant.txt");
		request.setFileMd5(storageFile.getFileMd5());
		request.setFileSize(storageFile.getFileSize());

		uploadService.instantUpload(ownerId, request);

		assertThat(userFileMapper.selectList(null))
			.anySatisfy(file -> {
				assertThat(file.getUserId()).isEqualTo(ownerId);
				assertThat(file.getFileName()).isEqualTo("instant.txt");
			});
		assertThat(sysUserMapper.selectById(ownerId).getUsedQuota()).isEqualTo(storageFile.getFileSize());
		assertThat(storageFileMapper.selectById(storageFile.getId()).getRefCount()).isEqualTo(2);
	}

	@Test
	void chunkUploadCanResumeAndMerge() {
		byte[] content = "abcdef".getBytes(StandardCharsets.UTF_8);
		ChunkInitRequest request = new ChunkInitRequest();
		request.setParentId(0L);
		request.setFileName("chunk.txt");
		request.setFileMd5(md5(content));
		request.setFileSize((long) content.length);
		request.setChunkSize(3L);

		UploadInitVO init = uploadService.initChunkUpload(ownerId, request);
		assertThat(init.getInstant()).isFalse();
		assertThat(init.getUploadId()).isNotBlank();

		uploadService.uploadChunk(ownerId, init.getUploadId(), 0, new MockMultipartFile("file", "0.part", "application/octet-stream", "abc".getBytes(StandardCharsets.UTF_8)));
		uploadService.uploadChunk(ownerId, init.getUploadId(), 1, new MockMultipartFile("file", "1.part", "application/octet-stream", "def".getBytes(StandardCharsets.UTF_8)));
		uploadService.mergeChunks(ownerId, init.getUploadId());

		assertThat(userFileMapper.selectList(null)).anyMatch(file -> "chunk.txt".equals(file.getFileName()));
		assertThat(storageFileMapper.selectList(null)).anyMatch(file -> md5(content).equals(file.getFileMd5()));
	}

	@Test
	void recyclePurgeReleasesQuota() {
		StorageFile storageFile = insertStorageFile("recycle");
		UserFile file = insertUserFile(ownerId, 0L, storageFile, "recycle.txt", 1);
		sysUserMapper.selectById(ownerId).setUsedQuota(storageFile.getFileSize());
		SysUser owner = sysUserMapper.selectById(ownerId);
		owner.setUsedQuota(storageFile.getFileSize());
		sysUserMapper.updateById(owner);

		recycleBinService.purge(ownerId, file.getId());

		assertThat(userFileMapper.selectById(file.getId())).isNull();
		assertThat(sysUserMapper.selectById(ownerId).getUsedQuota()).isZero();
	}

	@Test
	void shareSaveCopiesFileAndIncreasesCounters() {
		StorageFile storageFile = insertStorageFile("share");
		UserFile file = insertUserFile(ownerId, 0L, storageFile, "share.txt", 1);

		FileShare share = fileShareService.createShare(ownerId, file.getId(), null, 1);
		fileShareService.saveToMyDrive(targetId, share.getShareCode(), share.getExtractCode(), 0L);

		assertThat(userFileMapper.selectList(null))
			.anySatisfy(copied -> {
				assertThat(copied.getUserId()).isEqualTo(targetId);
				assertThat(copied.getFileName()).isEqualTo("share.txt");
			});
		assertThat(fileShareService.getByShareCode(share.getShareCode()).getSaveCount()).isEqualTo(1);
		assertThat(sysUserMapper.selectById(targetId).getUsedQuota()).isEqualTo(storageFile.getFileSize());
	}

	private Long createUser(String username, long quota) {
		SysUser user = new SysUser();
		user.setUsername(username);
		user.setPassword("encoded");
		user.setNickname(username);
		user.setRole("USER");
		user.setStatus(1);
		user.setTotalQuota(quota);
		user.setUsedQuota(0L);
		sysUserMapper.insert(user);
		return user.getId();
	}

	private StorageFile insertStorageFile(String seed) {
		StorageFile storageFile = new StorageFile();
		storageFile.setFileMd5(md5(seed.getBytes(StandardCharsets.UTF_8)));
		storageFile.setFileSize((long) seed.length());
		storageFile.setFileType("TEXT");
		storageFile.setMimeType("text/plain");
		storageFile.setBucketName("cloud-drive");
		storageFile.setObjectName("files/" + seed + ".txt");
		storageFile.setRefCount(1);
		storageFileMapper.insert(storageFile);
		return storageFile;
	}

	private UserFile insertUserFile(Long userId, Long parentId, StorageFile storageFile, String fileName, int status) {
		UserFile userFile = new UserFile();
		userFile.setUserId(userId);
		userFile.setParentId(parentId);
		userFile.setStorageFileId(storageFile.getId());
		userFile.setFileName(fileName);
		userFile.setFileExt("txt");
		userFile.setFileSize(storageFile.getFileSize());
		userFile.setFileCategory("TEXT");
		userFile.setIsFolder(0);
		userFile.setStatus(status);
		userFileMapper.insert(userFile);
		return userFile;
	}

	private String md5(byte[] bytes) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(bytes));
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
}
