package com.clouddrive.module.operation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.clouddrive.module.operation.entity.OperationLog;
import com.clouddrive.module.operation.mapper.OperationLogMapper;
import com.clouddrive.module.operation.service.OperationLogService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

	private final OperationLogMapper operationLogMapper;

	@Override
	public void save(OperationLog log) {
		operationLogMapper.insert(log);
	}

	@Override
	public List<OperationLog> listRecent(int limit) {
		int safeLimit = Math.max(1, Math.min(limit, 500));
		return operationLogMapper.selectList(new LambdaQueryWrapper<OperationLog>()
			.orderByDesc(OperationLog::getCreateTime)
			.last("limit " + safeLimit));
	}
}
