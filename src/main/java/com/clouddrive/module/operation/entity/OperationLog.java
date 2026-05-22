package com.clouddrive.module.operation.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.clouddrive.common.model.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("operation_log")
public class OperationLog extends BaseEntity {

	private Long userId;
	private String username;
	private String module;
	private String operation;
	private String requestUri;
	private String requestMethod;
	private String ip;
	private String userAgent;
	private Integer status;
	private String errorMessage;
}
