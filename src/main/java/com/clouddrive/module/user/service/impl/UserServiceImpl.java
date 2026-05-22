package com.clouddrive.module.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.exception.BusinessException;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.module.user.entity.SysUser;
import com.clouddrive.module.user.mapper.SysUserMapper;
import com.clouddrive.module.user.model.vo.QuotaVO;
import com.clouddrive.module.user.model.vo.UserVO;
import com.clouddrive.module.user.service.UserService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

	private final SysUserMapper sysUserMapper;
	private final PasswordEncoder passwordEncoder;

	@Override
	public SysUser getCurrentUser() {
		Long userId = UserContextHolder.getUserId();
		if (userId == null) {
			throw new BusinessException(ErrorCode.UNAUTHORIZED);
		}
		SysUser user = getById(userId);
		if (user == null) {
			throw new BusinessException(ErrorCode.UNAUTHORIZED);
		}
		return user;
	}

	@Override
	public UserVO getCurrentUserVO() {
		return toVO(getCurrentUser());
	}

	@Override
	public QuotaVO getCurrentQuota() {
		SysUser user = getCurrentUser();
		return new QuotaVO(user.getTotalQuota(), user.getUsedQuota(), user.getTotalQuota() - user.getUsedQuota());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateProfile(String nickname, String email, String phone, String avatarUrl) {
		SysUser user = getCurrentUser();
		user.setNickname(nickname);
		user.setEmail(email);
		user.setPhone(phone);
		if (avatarUrl != null) {
			user.setAvatarUrl(avatarUrl);
		}
		sysUserMapper.updateById(user);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updatePassword(String oldPassword, String newPassword) {
		SysUser user = getCurrentUser();
		if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
			throw new BusinessException(ErrorCode.USERNAME_OR_PASSWORD_ERROR);
		}
		user.setPassword(passwordEncoder.encode(newPassword));
		sysUserMapper.updateById(user);
	}

	@Override
	public SysUser getByUsername(String username) {
		return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
	}

	@Override
	public SysUser getById(Long id) {
		return sysUserMapper.selectById(id);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public SysUser save(SysUser user) {
		sysUserMapper.insert(user);
		return user;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void adjustQuota(Long userId, Long totalQuota) {
		SysUser user = getById(userId);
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
	@Transactional(rollbackFor = Exception.class)
	public void updateStatus(Long userId, Integer status) {
		SysUser user = getById(userId);
		if (user == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}
		user.setStatus(status);
		sysUserMapper.updateById(user);
	}

	@Override
	public List<SysUser> listAll() {
		return sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().orderByDesc(SysUser::getCreateTime));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void addUsedQuota(Long userId, long delta) {
		SysUser user = getById(userId);
		if (user == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}
		long next = user.getUsedQuota() + delta;
		if (next > user.getTotalQuota()) {
			throw new BusinessException(ErrorCode.QUOTA_NOT_ENOUGH);
		}
		user.setUsedQuota(next);
		sysUserMapper.updateById(user);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void subtractUsedQuota(Long userId, long delta) {
		SysUser user = getById(userId);
		if (user == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}
		long next = Math.max(0, user.getUsedQuota() - delta);
		user.setUsedQuota(next);
		sysUserMapper.updateById(user);
	}

	private UserVO toVO(SysUser user) {
		UserVO vo = new UserVO();
		vo.setId(user.getId());
		vo.setUsername(user.getUsername());
		vo.setNickname(user.getNickname());
		vo.setEmail(user.getEmail());
		vo.setPhone(user.getPhone());
		vo.setAvatarUrl(user.getAvatarUrl());
		vo.setRole(user.getRole());
		vo.setStatus(user.getStatus());
		vo.setTotalQuota(user.getTotalQuota());
		vo.setUsedQuota(user.getUsedQuota());
		return vo;
	}
}
