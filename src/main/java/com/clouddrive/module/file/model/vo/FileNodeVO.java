package com.clouddrive.module.file.model.vo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class FileNodeVO {

	private Long id;
	private Long parentId;
	private Long storageFileId;
	private String fileName;
	private String fileExt;
	private Long fileSize;
	private String fileCategory;
	private Integer isFolder;
	private Integer status;
	private LocalDateTime createTime;
	private LocalDateTime updateTime;
	private List<FileNodeVO> children = new ArrayList<>();
}
