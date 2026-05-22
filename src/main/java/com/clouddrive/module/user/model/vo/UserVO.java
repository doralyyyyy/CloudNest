package com.clouddrive.module.user.model.vo;

import lombok.Data;

@Data
public class UserVO {

	private Long id;
	private String username;
	private String nickname;
	private String email;
	private String phone;
	private String avatarUrl;
	private String role;
	private Integer status;
	private Long totalQuota;
	private Long usedQuota;
}
