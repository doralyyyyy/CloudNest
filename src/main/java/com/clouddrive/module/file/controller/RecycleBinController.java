package com.clouddrive.module.file.controller;

import com.clouddrive.common.annotation.OperationLog;
import com.clouddrive.common.model.Result;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.module.file.model.vo.FileItemVO;
import com.clouddrive.module.file.service.RecycleBinService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recycle-bin")
@RequiredArgsConstructor
public class RecycleBinController {

	private final RecycleBinService recycleBinService;

	@GetMapping
	public Result<List<FileItemVO>> list() {
		return Result.success(recycleBinService.list(UserContextHolder.getUserId()));
	}

	@PostMapping("/{id}/restore")
	@OperationLog(module = "recycle", operation = "restore")
	public Result<Void> restore(@PathVariable Long id) {
		recycleBinService.restore(UserContextHolder.getUserId(), id);
		return Result.success(null);
	}

	@DeleteMapping("/{id}")
	@OperationLog(module = "recycle", operation = "purge")
	public Result<Void> purge(@PathVariable Long id) {
		recycleBinService.purge(UserContextHolder.getUserId(), id);
		return Result.success(null);
	}

	@DeleteMapping("/clear")
	@OperationLog(module = "recycle", operation = "clear")
	public Result<Void> clear() {
		recycleBinService.clear(UserContextHolder.getUserId());
		return Result.success(null);
	}
}
