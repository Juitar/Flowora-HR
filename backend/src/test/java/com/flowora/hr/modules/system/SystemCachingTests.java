package com.flowora.hr.modules.system;

import com.flowora.hr.modules.system.entity.SysConfig;
import com.flowora.hr.modules.system.entity.SysDictItem;
import com.flowora.hr.modules.system.entity.SysDictType;
import com.flowora.hr.modules.system.mapper.SysConfigMapper;
import com.flowora.hr.modules.system.mapper.SysDictItemMapper;
import com.flowora.hr.modules.system.mapper.SysDictTypeMapper;
import com.flowora.hr.modules.system.service.DictionaryQueryService;
import com.flowora.hr.modules.system.service.SystemConfigService;
import com.flowora.hr.modules.system.service.impl.DictionaryQueryServiceImpl;
import com.flowora.hr.modules.system.service.impl.SystemConfigServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(SystemCachingTests.CacheTestConfiguration.class)
class SystemCachingTests {
    @Autowired private SystemConfigService configs;
    @Autowired private DictionaryQueryService dictionaries;
    @Autowired private SysConfigMapper configMapper;
    @Autowired private SysDictTypeMapper typeMapper;
    @Autowired private SysDictItemMapper itemMapper;
    @Autowired private CacheManager cacheManager;

    @BeforeEach
    void clearCaches() {
        cacheManager.getCache("systemConfig").clear();
        cacheManager.getCache("dictionary").clear();
        reset(configMapper, typeMapper, itemMapper);
    }

    @Test
    void cachesSystemConfigByKey() {
        SysConfig config = new SysConfig(); config.setConfigValue("60"); config.setIsDeleted(0);
        when(configMapper.selectOne(any())).thenReturn(config);

        assertEquals("60", configs.getString("notification.retry.interval", "30"));
        assertEquals("60", configs.getString("notification.retry.interval", "different-default"));

        verify(configMapper, times(1)).selectOne(any());
    }

    @Test
    void cachesEnabledDictionaryItemsByDictionaryCode() {
        SysDictType type = new SysDictType(); type.setId(3L); type.setEnabled(true); type.setIsDeleted(0);
        SysDictItem item = new SysDictItem(); item.setDictTypeId(3L); item.setItemValue("PENDING"); item.setEnabled(true); item.setIsDeleted(0);
        when(typeMapper.selectOne(any())).thenReturn(type);
        when(itemMapper.selectList(any())).thenReturn(List.of(item));

        assertEquals(1, dictionaries.enabledItems("leave_status").size());
        assertEquals(1, dictionaries.enabledItems("leave_status").size());

        verify(typeMapper, times(1)).selectOne(any());
        verify(itemMapper, times(1)).selectList(any());
    }

    @Configuration
    @EnableCaching
    static class CacheTestConfiguration {
        @Bean CacheManager cacheManager() { return new ConcurrentMapCacheManager("systemConfig", "dictionary"); }
        @Bean SysConfigMapper configMapper() { return mock(SysConfigMapper.class); }
        @Bean SysDictTypeMapper typeMapper() { return mock(SysDictTypeMapper.class); }
        @Bean SysDictItemMapper itemMapper() { return mock(SysDictItemMapper.class); }
        @Bean SystemConfigService configs(SysConfigMapper mapper) { return new SystemConfigServiceImpl(mapper); }
        @Bean DictionaryQueryService dictionaries(SysDictTypeMapper types, SysDictItemMapper items) { return new DictionaryQueryServiceImpl(types, items); }
    }
}
