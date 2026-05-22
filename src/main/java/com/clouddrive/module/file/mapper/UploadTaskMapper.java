package com.clouddrive.module.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.clouddrive.module.file.entity.UploadTask;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UploadTaskMapper extends BaseMapper<UploadTask> {
}
