package com.clouddrive.module.file.controller;

import com.clouddrive.common.model.Result;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.module.file.service.MediaService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class MediaController {

	private final MediaService mediaService;

	@GetMapping("/{id}/download")
	public void download(@PathVariable Long id, HttpServletResponse response) throws IOException {
		mediaService.download(UserContextHolder.getUserId(), id, response);
	}

	@PostMapping("/batch-download")
	public void batchDownload(@RequestBody List<Long> ids, HttpServletResponse response) throws IOException {
		mediaService.downloadBatch(UserContextHolder.getUserId(), ids, response);
	}

	@GetMapping("/{id}/preview")
	public Result<String> preview(@PathVariable Long id) {
		return Result.success(mediaService.preview(UserContextHolder.getUserId(), id));
	}
}
