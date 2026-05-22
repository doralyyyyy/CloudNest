package com.clouddrive.module.file.model.vo;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UploadStatusVO {

	private String uploadId;
	private Integer totalChunks;
	private Integer uploadedChunks;
	private List<String> chunkIndexes;
	private String status;
}
