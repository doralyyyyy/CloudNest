package com.clouddrive.module.file.model.vo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class FolderTreeVO {

	private Long id;
	private Long parentId;
	private String fileName;
	private Integer isFolder;
	private Integer status;
	private LocalDateTime createTime;
	private List<FolderTreeVO> children = new ArrayList<>();
}
