package com.clouddrive.module.file.controller;

import com.clouddrive.common.annotation.OperationLog;
import com.clouddrive.common.model.Result;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.module.file.entity.UploadTask;
import com.clouddrive.module.file.model.dto.ChunkInitRequest;
import com.clouddrive.module.file.model.dto.InstantUploadCheckRequest;
import com.clouddrive.module.file.model.vo.UploadInitVO;
import com.clouddrive.module.file.model.vo.UploadStatusVO;
import com.clouddrive.module.file.service.UploadTaskService;
import com.clouddrive.module.file.service.UploadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {

	private final UploadService uploadService;
	private final UploadTaskService uploadTaskService;

	@PostMapping("/simple")
	@OperationLog(module = "upload", operation = "simpleUpload")
	public Result<Void> simple(@RequestParam Long parentId,
			@RequestParam String fileName,
			@RequestParam String fileMd5,
			@RequestPart MultipartFile file) {
		uploadService.simpleUpload(UserContextHolder.getUserId(), parentId, fileName, fileMd5, file);
		return Result.success(null);
	}

	@PostMapping("/instant/check")
	public Result<Boolean> instantCheck(@Valid @RequestBody InstantUploadCheckRequest request) {
		return Result.success(uploadService.instantUploadCheck(UserContextHolder.getUserId(), request));
	}

	@PostMapping("/instant")
	@OperationLog(module = "upload", operation = "instantUpload")
	public Result<Void> instant(@Valid @RequestBody InstantUploadCheckRequest request) {
		uploadService.instantUpload(UserContextHolder.getUserId(), request);
		return Result.success(null);
	}

	@PostMapping("/chunk/init")
	public Result<UploadInitVO> init(@Valid @RequestBody ChunkInitRequest request) {
		return Result.success(uploadService.initChunkUpload(UserContextHolder.getUserId(), request));
	}

	@PostMapping("/chunk")
	public Result<Void> chunk(@RequestParam String uploadId,
			@RequestParam Integer chunkIndex,
			@RequestPart MultipartFile file) {
		uploadService.uploadChunk(UserContextHolder.getUserId(), uploadId, chunkIndex, file);
		return Result.success(null);
	}

	@GetMapping("/chunk/{uploadId}/status")
	public Result<UploadStatusVO> status(@PathVariable String uploadId) {
		UploadTask task = uploadTaskService.getByUploadId(uploadId);
		return Result.success(uploadService.buildStatus(task));
	}

	@PostMapping("/chunk/{uploadId}/merge")
	@OperationLog(module = "upload", operation = "mergeChunks")
	public Result<Void> merge(@PathVariable String uploadId) {
		uploadService.mergeChunks(UserContextHolder.getUserId(), uploadId);
		return Result.success(null);
	}

	@DeleteMapping("/chunk/{uploadId}")
	public Result<Void> cancel(@PathVariable String uploadId) {
		uploadService.cancelUpload(UserContextHolder.getUserId(), uploadId);
		return Result.success(null);
	}
}
