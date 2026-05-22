package com.clouddrive.module.file.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RenameFileRequest {

	@NotBlank(message = "newName is required")
	@Size(max = 255, message = "newName too long")
	private String newName;
}
