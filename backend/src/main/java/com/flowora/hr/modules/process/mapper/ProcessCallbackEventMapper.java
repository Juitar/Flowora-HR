package com.flowora.hr.modules.process.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProcessCallbackEventMapper extends BaseMapper<ProcessCallbackEvent> {
}
