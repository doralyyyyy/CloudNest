package com.clouddrive.module.operation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.clouddrive.module.operation.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLog> {
}
