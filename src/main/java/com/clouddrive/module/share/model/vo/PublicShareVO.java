package com.clouddrive.module.share.model.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PublicShareVO {

	private String shareCode;
	private String fileName;
	private Long fileId;
	private Long fileSize;
	private Integer status;
	private LocalDateTime expireTime;
	private Integer viewCount;
	private Integer saveCount;
	private Integer downloadCount;
}
