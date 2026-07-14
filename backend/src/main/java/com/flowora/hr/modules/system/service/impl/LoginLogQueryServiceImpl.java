package com.flowora.hr.modules.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.system.entity.SysLoginLog;
import com.flowora.hr.modules.system.mapper.SysLoginLogMapper;
import com.flowora.hr.modules.system.service.LoginLogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LoginLogQueryServiceImpl implements LoginLogQueryService {
    private final SysLoginLogMapper mapper;
    @Override public List<SysLoginLog> byUser(Long userId, int limit) {
        return mapper.selectList(new LambdaQueryWrapper<SysLoginLog>().eq(SysLoginLog::getUserId, userId)
                .orderByDesc(SysLoginLog::getLoginTime).last("LIMIT " + Math.min(Math.max(limit, 1), 200)));
    }
}
