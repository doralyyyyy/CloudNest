package com.clouddrive.module.file.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChunkInitRequest {

	@NotNull(message = "parentId is required")
	private Long parentId = 0L;

	@NotBlank(message = "fileName is required")
	@Size(max = 255, message = "fileName too long")
	private String fileName;

	@NotBlank(message = "fileMd5 is required")
	@Size(min = 32, max = 32, message = "fileMd5 invalid")
	private String fileMd5;

	@NotNull(message = "fileSize is required")
	private Long fileSize;

	@NotNull(message = "chunkSize is required")
	private Long chunkSize;
}
