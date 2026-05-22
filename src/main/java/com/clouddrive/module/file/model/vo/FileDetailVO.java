package com.clouddrive.module.file.model.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class FileDetailVO {

	private Long id;
	private Long userId;
	private Long parentId;
	private Long storageFileId;
	private String fileName;
	private String fileExt;
	private Long fileSize;
	private String fileCategory;
	private Integer isFolder;
	private Integer status;
	private LocalDateTime deletedTime;
	private LocalDateTime createTime;
	private LocalDateTime updateTime;
}
