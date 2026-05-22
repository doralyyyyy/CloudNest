package com.clouddrive.module.file.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateFolderRequest {

	@NotNull(message = "parentId is required")
	private Long parentId = 0L;

	@NotBlank(message = "folderName is required")
	@Size(max = 255, message = "folderName too long")
	private String folderName;
}
