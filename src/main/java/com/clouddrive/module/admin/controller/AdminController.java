package com.clouddrive.module.admin.controller;

import com.clouddrive.common.annotation.OperationLog;
import com.clouddrive.common.annotation.RequireAdmin;
import com.clouddrive.common.model.Result;
import com.clouddrive.module.admin.model.vo.AdminStatisticsVO;
import com.clouddrive.module.admin.model.vo.SystemConfigVO;
import com.clouddrive.module.admin.service.AdminService;
import com.clouddrive.module.share.entity.FileShare;
import com.clouddrive.module.user.entity.SysUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@RequireAdmin
public class AdminController {

	private final AdminService adminService;

	@GetMapping("/users")
	public Result<List<SysUser>> users() {
		return Result.success(adminService.listUsers());
	}

	@PutMapping("/users/{id}/status")
	@OperationLog(module = "admin", operation = "updateUserStatus")
	public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
		adminService.updateUserStatus(id, status);
		return Result.success(null);
	}

	@PutMapping("/users/{id}/quota")
	@OperationLog(module = "admin", operation = "updateUserQuota")
	public Result<Void> quota(@PathVariable Long id, @RequestParam Long totalQuota) {
		adminService.adjustUserQuota(id, totalQuota);
		return Result.success(null);
	}

	@GetMapping("/files/statistics")
	public Result<AdminStatisticsVO> statistics() {
		return Result.success(adminService.statistics());
	}

	@GetMapping("/shares")
	public Result<List<FileShare>> shares() {
		return Result.success(adminService.listShares());
	}

	@GetMapping("/logs")
	public Result<List<com.clouddrive.module.operation.entity.OperationLog>> logs(@RequestParam(defaultValue = "100") Integer limit) {
		return Result.success(adminService.listOperationLogs(limit));
	}

	@GetMapping("/system/config")
	public Result<SystemConfigVO> config() {
		return Result.success(adminService.systemConfig());
	}
}
