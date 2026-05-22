package com.clouddrive.module.share.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.clouddrive.common.model.entity.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("file_share")
public class FileShare extends BaseEntity {

	private Long userId;
	private Long fileId;
	private String shareCode;
	private String extractCode;
	private LocalDateTime expireTime;
	private Integer status;
	private Integer viewCount;
	private Integer saveCount;
	private Integer downloadCount;
}
