package com.clouddrive.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.clouddrive.common.model.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

	private String username;
	private String password;
	private String nickname;
	private String email;
	private String phone;
	private String avatarUrl;
	private String role;
	private Integer status;
	private Long totalQuota;
	private Long usedQuota;

	@TableField(exist = false)
	private String token;
}
