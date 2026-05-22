package com.clouddrive.module.file.controller;

import com.clouddrive.common.annotation.OperationLog;
import com.clouddrive.common.model.Result;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.module.file.model.dto.MoveFileRequest;
import com.clouddrive.module.file.model.dto.RenameFileRequest;
import com.clouddrive.module.file.model.vo.FileDetailVO;
import com.clouddrive.module.file.model.vo.FileItemVO;
import com.clouddrive.module.file.service.FileService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

	private final FileService fileService;

	@GetMapping
	public Result<List<FileItemVO>> list(@RequestParam(defaultValue = "0") Long parentId) {
		return Result.success(fileService.listFiles(UserContextHolder.getUserId(), parentId));
	}

	@GetMapping("/search")
	public Result<List<FileItemVO>> search(@RequestParam(required = false) Long parentId,
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) String category,
			@RequestParam(required = false) String sortBy,
			@RequestParam(required = false) String order,
			@RequestParam(defaultValue = "1") Integer pageNo,
			@RequestParam(defaultValue = "20") Integer pageSize) {
		return Result.success(fileService.search(UserContextHolder.getUserId(), parentId, keyword, category, sortBy, order, pageNo, pageSize));
	}

	@GetMapping("/{id}")
	public Result<FileDetailVO> detail(@PathVariable Long id) {
		return Result.success(fileService.detail(UserContextHolder.getUserId(), id));
	}

	@PutMapping("/{id}/rename")
	@OperationLog(module = "file", operation = "renameFile")
	public Result<Void> rename(@PathVariable Long id, @Valid @RequestBody RenameFileRequest request) {
		fileService.rename(UserContextHolder.getUserId(), id, request.getNewName());
		return Result.success(null);
	}

	@PutMapping("/{id}/move")
	@OperationLog(module = "file", operation = "moveFile")
	public Result<Void> move(@PathVariable Long id, @Valid @RequestBody MoveFileRequest request) {
		fileService.move(UserContextHolder.getUserId(), id, request.getTargetParentId());
		return Result.success(null);
	}

	@DeleteMapping("/{id}")
	@OperationLog(module = "file", operation = "deleteFile")
	public Result<Void> delete(@PathVariable Long id) {
		fileService.deleteToRecycleBin(UserContextHolder.getUserId(), id);
		return Result.success(null);
	}

	@PostMapping("/batch-delete")
	public Result<Void> batchDelete(@RequestBody List<Long> ids) {
		fileService.batchDeleteToRecycleBin(UserContextHolder.getUserId(), ids);
		return Result.success(null);
	}
}
