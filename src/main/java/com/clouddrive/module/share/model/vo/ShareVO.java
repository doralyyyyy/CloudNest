package com.clouddrive.module.share.model.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ShareVO {

	private Long id;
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
