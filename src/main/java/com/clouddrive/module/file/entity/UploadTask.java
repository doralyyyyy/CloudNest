package com.clouddrive.module.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.clouddrive.common.model.entity.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("upload_task")
public class UploadTask extends BaseEntity {

	private String uploadId;
	private Long userId;
	private Long parentId;
	private String fileName;
	private String fileMd5;
	private Long fileSize;
	private Long chunkSize;
	private Integer totalChunks;
	private Integer uploadedChunks;
	private String status;
	private LocalDateTime expireTime;
}
