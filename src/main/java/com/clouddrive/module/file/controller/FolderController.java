package com.clouddrive.module.file.controller;

import com.clouddrive.common.annotation.OperationLog;
import com.clouddrive.common.model.Result;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.module.file.entity.UserFile;
import com.clouddrive.module.file.model.dto.CreateFolderRequest;
import com.clouddrive.module.file.model.vo.FolderTreeVO;
import com.clouddrive.module.file.service.FolderService;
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
@RequestMapping("/api/folders")
@RequiredArgsConstructor
public class FolderController {

	private final FolderService folderService;

	@PostMapping
	@OperationLog(module = "folder", operation = "createFolder")
	public Result<UserFile> create(@Valid @RequestBody CreateFolderRequest request) {
		return Result.success(folderService.createFolder(UserContextHolder.getUserId(), request));
	}

	@PutMapping("/{id}/rename")
	@OperationLog(module = "folder", operation = "renameFolder")
	public Result<Void> rename(@PathVariable Long id, @Valid @RequestBody com.clouddrive.module.file.model.dto.RenameFileRequest request) {
		folderService.renameFolder(UserContextHolder.getUserId(), id, request.getNewName());
		return Result.success(null);
	}

	@PutMapping("/{id}/move")
	@OperationLog(module = "folder", operation = "moveFolder")
	public Result<Void> move(@PathVariable Long id, @Valid @RequestBody com.clouddrive.module.file.model.dto.MoveFileRequest request) {
		folderService.moveFolder(UserContextHolder.getUserId(), id, request.getTargetParentId());
		return Result.success(null);
	}

	@GetMapping("/tree")
	public Result<List<FolderTreeVO>> tree(@RequestParam(defaultValue = "0") Long parentId) {
		return Result.success(folderService.tree(UserContextHolder.getUserId(), parentId));
	}

	@DeleteMapping("/{id}")
	@OperationLog(module = "folder", operation = "deleteFolder")
	public Result<Void> delete(@PathVariable Long id) {
		folderService.deleteFolderToRecycleBin(UserContextHolder.getUserId(), id);
		return Result.success(null);
	}
}
