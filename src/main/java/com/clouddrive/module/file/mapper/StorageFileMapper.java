package com.clouddrive.module.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.clouddrive.module.file.entity.StorageFile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StorageFileMapper extends BaseMapper<StorageFile> {
}
