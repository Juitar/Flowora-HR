package com.flowora.hr.modules.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.system.entity.SysDictItem;
import com.flowora.hr.modules.system.entity.SysDictType;
import com.flowora.hr.modules.system.mapper.SysDictItemMapper;
import com.flowora.hr.modules.system.mapper.SysDictTypeMapper;
import com.flowora.hr.modules.system.service.DictionaryQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import java.util.List;

@Service @RequiredArgsConstructor
public class DictionaryQueryServiceImpl implements DictionaryQueryService {
    private final SysDictTypeMapper typeMapper; private final SysDictItemMapper itemMapper;
    @Override @Cacheable(cacheNames = "dictionary", key = "#dictCode") public List<SysDictItem> enabledItems(String dictCode) {
        SysDictType type = typeMapper.selectOne(new LambdaQueryWrapper<SysDictType>().eq(SysDictType::getDictCode, dictCode).eq(SysDictType::getEnabled, true).eq(SysDictType::getIsDeleted, 0));
        if (type == null) return List.of();
        return itemMapper.selectList(new LambdaQueryWrapper<SysDictItem>().eq(SysDictItem::getDictTypeId, type.getId()).eq(SysDictItem::getEnabled, true).eq(SysDictItem::getIsDeleted, 0).orderByAsc(SysDictItem::getSortOrder));
    }
}
