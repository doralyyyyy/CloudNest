package com.clouddrive.module.admin.service;

import com.clouddrive.module.admin.model.vo.AdminStatisticsVO;
import com.clouddrive.module.admin.model.vo.SystemConfigVO;
import com.clouddrive.module.operation.entity.OperationLog;
import com.clouddrive.module.share.entity.FileShare;
import com.clouddrive.module.user.entity.SysUser;
import java.util.List;

public interface AdminService {

	List<SysUser> listUsers();

	void updateUserStatus(Long userId, Integer status);

	void adjustUserQuota(Long userId, Long totalQuota);

	AdminStatisticsVO statistics();

	List<FileShare> listShares();

	List<OperationLog> listOperationLogs(int limit);

	SystemConfigVO systemConfig();
}
