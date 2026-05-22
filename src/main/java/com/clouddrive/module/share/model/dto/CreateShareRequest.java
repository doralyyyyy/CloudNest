package com.clouddrive.module.share.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateShareRequest {

	@NotNull(message = "fileId is required")
	private Long fileId;

	private Integer expireDays;
}
