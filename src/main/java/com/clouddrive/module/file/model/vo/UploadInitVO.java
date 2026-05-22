package com.clouddrive.module.file.model.vo;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UploadInitVO {

	private String uploadId;
	private List<String> uploadedChunks;
	private Boolean instant;
}
