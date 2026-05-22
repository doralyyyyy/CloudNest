package com.clouddrive.module.file.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MoveFileRequest {

	@NotNull(message = "targetParentId is required")
	private Long targetParentId;
}
