package com.clouddrive.module.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.config.AppProperties;
import com.clouddrive.module.admin.model.vo.AdminStatisticsVO;
import com.clouddrive.module.admin.model.vo.SystemConfigVO;
import com.clouddrive.module.admin.service.AdminService;
import com.clouddrive.module.file.entity.StorageFile;
import com.clouddrive.module.file.mapper.StorageFileMapper;
import com.clouddrive.module.file.mapper.UserFileMapper;
import com.clouddrive.module.operation.entity.OperationLog;
import com.clouddrive.module.operation.service.OperationLogService;
import com.clouddrive.module.share.entity.FileShare;
import com.clouddrive.module.share.mapper.FileShareMapper;
import com.clouddrive.module.user.entity.SysUser;
import com.clouddrive.module.user.mapper.SysUserMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

	private final SysUserMapper sysUserMapper;
	private final UserFileMapper userFileMapper;
	private final StorageFileMapper storageFileMapper;
	private final FileShareMapper fileShareMapper;
	private final OperationLogService operationLogService;
	private final AppProperties appProperties;

	@Override
	public List<SysUser> listUsers() {
		return sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().orderByDesc(SysUser::getCreateTime));
	}

	@Override
	public void updateUserStatus(Long userId, Integer status) {
		SysUser user = sysUserMapper.selectById(userId);
		if (user == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}
		user.setStatus(status);
		sysUserMapper.updateById(user);
	}

	@Override
	public void adjustUserQuota(Long userId, Long totalQuota) {
		SysUser user = sysUserMapper.selectById(userId);
		if (user == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}
		if (totalQuota < user.getUsedQuota()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "quota cannot be smaller than used quota");
		}
		user.setTotalQuota(totalQuota);
		sysUserMapper.updateById(user);
	}

	@Override
	public AdminStatisticsVO statistics() {
		AdminStatisticsVO vo = new AdminStatisticsVO();
		vo.setUserTotal(sysUserMapper.selectCount(new LambdaQueryWrapper<>()));
		vo.setFileTotal(userFileMapper.selectCount(new LambdaQueryWrapper<>()));
		vo.setPhysicalFileSize(storageFileMapper.selectList(null).stream().mapToLong(StorageFile::getFileSize).sum());
		vo.setLogicalFileSize(userFileMapper.selectList(null).stream().mapToLong(f -> f.getFileSize() == null ? 0 : f.getFileSize()).sum());
		LocalDateTime start = LocalDate.now().atStartOfDay();
		vo.setTodayUploadCount(userFileMapper.selectCount(new LambdaQueryWrapper<com.clouddrive.module.file.entity.UserFile>().ge(com.clouddrive.module.file.entity.UserFile::getCreateTime, start)));
		vo.setTodayShareCount(fileShareMapper.selectCount(new LambdaQueryWrapper<FileShare>().ge(FileShare::getCreateTime, start)));
		return vo;
	}

	@Override
	public List<FileShare> listShares() {
		return fileShareMapper.selectList(new LambdaQueryWrapper<FileShare>().orderByDesc(FileShare::getCreateTime));
	}

	@Override
	public List<OperationLog> listOperationLogs(int limit) {
		return operationLogService.listRecent(limit);
	}

	@Override
	public SystemConfigVO systemConfig() {
		return new SystemConfigVO(
			appProperties.getUpload().getMaxFileSizeMb(),
			appProperties.getUpload().getChunkSizeMb(),
			appProperties.getUpload().getTaskExpireDays(),
			appProperties.getRecycleBin().getKeepDays(),
			appProperties.getQuota().getDefaultUserQuotaBytes(),
			appProperties.getStorage().getBucket());
	}
}
