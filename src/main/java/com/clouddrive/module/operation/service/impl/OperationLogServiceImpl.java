package com.clouddrive.module.operation.service.impl;

import com.clouddrive.module.operation.entity.OperationLog;
import com.clouddrive.module.operation.mapper.OperationLogMapper;
import com.clouddrive.module.operation.service.OperationLogService;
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
}
