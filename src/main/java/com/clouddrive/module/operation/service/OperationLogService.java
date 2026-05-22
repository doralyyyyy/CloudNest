package com.clouddrive.module.operation.service;

import com.clouddrive.module.operation.entity.OperationLog;
import java.util.List;

public interface OperationLogService {

	void save(OperationLog log);

	List<OperationLog> listRecent(int limit);
}
