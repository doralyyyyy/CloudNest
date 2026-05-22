package com.clouddrive.module.user.service;

import com.clouddrive.module.user.entity.SysUser;
import com.clouddrive.module.user.model.vo.QuotaVO;
import com.clouddrive.module.user.model.vo.UserVO;
import java.util.List;

public interface UserService {

	SysUser getCurrentUser();

	UserVO getCurrentUserVO();

	QuotaVO getCurrentQuota();

	void updateProfile(String nickname, String email, String phone, String avatarUrl);

	void updatePassword(String oldPassword, String newPassword);

	SysUser getByUsername(String username);

	SysUser getById(Long id);

	SysUser save(SysUser user);

	void adjustQuota(Long userId, Long totalQuota);

	void updateStatus(Long userId, Integer status);

	List<SysUser> listAll();

	void addUsedQuota(Long userId, long delta);

	void subtractUsedQuota(Long userId, long delta);
}
