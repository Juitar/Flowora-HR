package com.flowora.hr.modules.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.modules.system.entity.SysConfig;
import com.flowora.hr.modules.system.mapper.SysConfigMapper;
import com.flowora.hr.modules.system.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service @RequiredArgsConstructor
public class SystemConfigServiceImpl implements SystemConfigService {
    private final SysConfigMapper mapper;
    @Override @Cacheable(cacheNames = "systemConfig", key = "#key")
    public String getString(String key, String defaultValue) {
        SysConfig config = mapper.selectOne(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, key).eq(SysConfig::getIsDeleted, 0));
        return config == null ? defaultValue : config.getConfigValue();
    }
    @Override public List<SysConfig> list() { return mapper.selectList(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getIsDeleted, 0)); }
    @Override @CacheEvict(cacheNames = "systemConfig", allEntries = true)
    public SysConfig update(Long id, String value) {
        SysConfig config = mapper.selectById(id);
        if (config == null || Integer.valueOf(1).equals(config.getIsDeleted())) throw new BusinessException(ErrorCodes.NOT_FOUND, "参数不存在");
        if (!Boolean.TRUE.equals(config.getEditable())) throw new BusinessException(ErrorCodes.FORBIDDEN, "该参数不可编辑");
        config.setConfigValue(value); mapper.updateById(config); return config;
    }
}
