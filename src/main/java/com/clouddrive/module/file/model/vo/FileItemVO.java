package com.clouddrive.module.file.model.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class FileItemVO {

	private Long id;
	private Long parentId;
	private String fileName;
	private String fileExt;
	private Long fileSize;
	private String fileCategory;
	private Integer isFolder;
	private Integer status;
	private String previewUrl;
	private String downloadUrl;
	private LocalDateTime createTime;
	private LocalDateTime updateTime;
}
