package com.clouddrive.module.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.clouddrive.common.model.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("storage_file")
public class StorageFile extends BaseEntity {

	private String fileMd5;
	private Long fileSize;
	private String fileType;
	private String mimeType;
	private String bucketName;
	private String objectName;
	private Integer refCount;
}
