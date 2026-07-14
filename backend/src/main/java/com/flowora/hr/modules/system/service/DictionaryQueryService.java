package com.flowora.hr.modules.system.service;
import com.flowora.hr.modules.system.entity.SysDictItem;
import java.util.List;
public interface DictionaryQueryService { List<SysDictItem> enabledItems(String dictCode); }
