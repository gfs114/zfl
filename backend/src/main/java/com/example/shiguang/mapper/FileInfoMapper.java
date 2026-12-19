package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.FileInfo;
import org.apache.ibatis.annotations.Mapper;

/** 文件元数据表 Mapper：基础 CRUD。 */
@Mapper
public interface FileInfoMapper extends BaseMapper<FileInfo> {
}