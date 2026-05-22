package com.clouddrive.module.share.controller;

import com.clouddrive.common.annotation.OperationLog;
import com.clouddrive.common.model.Result;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.module.share.entity.FileShare;
import com.clouddrive.module.share.model.dto.CreateShareRequest;
import com.clouddrive.module.share.model.dto.VerifyShareRequest;
import com.clouddrive.module.share.model.vo.PublicShareVO;
import com.clouddrive.module.share.model.vo.ShareVO;
import com.clouddrive.module.file.service.MediaService;
import com.clouddrive.module.share.service.FileShareService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shares")
@RequiredArgsConstructor
public class ShareController {

	private final FileShareService fileShareService;
	private final MediaService mediaService;

	@PostMapping
	@OperationLog(module = "share", operation = "createShare")
	public Result<ShareVO> create(@Valid @RequestBody CreateShareRequest request) {
		FileShare share = fileShareService.createShare(UserContextHolder.getUserId(), request.getFileId(), null, request.getExpireDays());
		return Result.success(toVO(share));
	}

	@GetMapping("/my")
	public Result<List<ShareVO>> my() {
		return Result.success(fileShareService.listMyShares(UserContextHolder.getUserId()).stream().map(this::toVO).toList());
	}

	@DeleteMapping("/{id}")
	@OperationLog(module = "share", operation = "cancelShare")
	public Result<Void> cancel(@PathVariable Long id) {
		fileShareService.cancelShare(UserContextHolder.getUserId(), id);
		return Result.success(null);
	}

	@GetMapping("/public/{shareCode}")
	public Result<PublicShareVO> publicInfo(@PathVariable String shareCode) {
		return Result.success(fileShareService.publicInfo(shareCode));
	}

	@PostMapping("/public/{shareCode}/verify")
	public Result<Boolean> verify(@PathVariable String shareCode, @Valid @RequestBody VerifyShareRequest request) {
		fileShareService.verifyExtractCode(shareCode, request.getExtractCode());
		return Result.success(true);
	}

	@PostMapping("/public/{shareCode}/save")
	public Result<Void> save(@PathVariable String shareCode, @Valid @RequestBody VerifyShareRequest request) {
		fileShareService.saveToMyDrive(UserContextHolder.getUserId(), shareCode, request.getExtractCode(), request.getTargetParentId());
		return Result.success(null);
	}

	@GetMapping("/public/{shareCode}/download")
	public Result<String> download(@PathVariable String shareCode, @RequestParam String extractCode) {
		return Result.success(mediaService.shareDownloadUrl(shareCode, extractCode));
	}

	@GetMapping("/public/{shareCode}/download-zip")
	public void downloadZip(@PathVariable String shareCode, @RequestParam String extractCode, HttpServletResponse response) throws IOException {
		mediaService.shareDownloadZip(shareCode, extractCode, response);
	}

	private ShareVO toVO(FileShare share) {
		if (share == null) {
			return null;
		}
		ShareVO vo = new ShareVO();
		vo.setId(share.getId());
		vo.setUserId(share.getUserId());
		vo.setFileId(share.getFileId());
		vo.setShareCode(share.getShareCode());
		vo.setExtractCode(share.getExtractCode());
		vo.setExpireTime(share.getExpireTime());
		vo.setStatus(share.getStatus());
		vo.setViewCount(share.getViewCount());
		vo.setSaveCount(share.getSaveCount());
		vo.setDownloadCount(share.getDownloadCount());
		return vo;
	}
}
