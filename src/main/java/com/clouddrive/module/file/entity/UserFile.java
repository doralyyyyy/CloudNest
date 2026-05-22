package com.clouddrive.module.file.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.clouddrive.common.model.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_file")
public class UserFile extends BaseEntity {

	private Long userId;
	private Long parentId;
	private Long storageFileId;
	private String fileName;
	private String fileExt;
	private Long fileSize;
	private String fileCategory;
	private Integer isFolder;
	private Integer status;
	private java.time.LocalDateTime deletedTime;

	@TableField(exist = false)
	private Boolean restored;
}
