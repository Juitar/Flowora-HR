package com.flowora.hr.modules.salary.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.SalaryAccountCommand;
import com.flowora.hr.modules.salary.dto.SalaryItemCommand;
import com.flowora.hr.modules.salary.entity.SalaryAccount;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.mapper.SalaryAccountMapper;
import com.flowora.hr.modules.salary.mapper.SalaryItemMapper;
import com.flowora.hr.modules.salary.service.SalaryConfigurationService;
import com.flowora.hr.modules.salary.service.SalaryFormulaEngine;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import com.flowora.hr.modules.salary.service.SalaryAccountScopeValidator;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Service
public class SalaryConfigurationServiceImpl implements SalaryConfigurationService {
    @Autowired(required = false)
    private SalaryAccountScopeValidator scopeValidator;
    private static final Set<String> SCOPE_TYPES = Set.of("DEPT", "POSITION", "LEVEL", "EMPLOYEE");
    private static final Set<String> STATUSES = Set.of("ENABLED", "DISABLED");
    private static final Set<String> ITEM_TYPES = Set.of("EARNING", "DEDUCTION", "TAX", "NET");

    private final SalaryAccountMapper accountMapper;
    private final SalaryItemMapper itemMapper;
    private final SalaryFormulaEngine formulaEngine;
    private final ObjectMapper objectMapper;

    public SalaryConfigurationServiceImpl(SalaryAccountMapper accountMapper, SalaryItemMapper itemMapper,
                                          SalaryFormulaEngine formulaEngine, ObjectMapper objectMapper) {
        this.accountMapper = accountMapper;
        this.itemMapper = itemMapper;
        this.formulaEngine = formulaEngine;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public SalaryAccount createAccount(SalaryAccountCommand command) {
        validateAccount(command);
        SalaryAccount account = new SalaryAccount();
        applyAccount(account, command);
        account.setCreatorId(command.operatorId());
        account.setCreateTime(LocalDateTime.now());
        accountMapper.insert(account);
        return account;
    }

    @Override
    @Transactional
    public SalaryAccount updateAccount(Long accountId, SalaryAccountCommand command) {
        validateAccount(command);
        SalaryAccount account = accountMapper.selectById(accountId);
        if (account == null) {
            throw business("薪资账套不存在");
        }
        applyAccount(account, command);
        accountMapper.updateById(account);
        return account;
    }

    @Override
    @Transactional
    public SalaryItem createItem(SalaryItemCommand command) {
        validateItem(command, null);
        SalaryItem item = new SalaryItem();
        applyItem(item, command);
        insertItem(item);
        return item;
    }

    @Override
    @Transactional
    public SalaryItem updateItem(Long itemId, SalaryItemCommand command) {
        SalaryItem item = itemMapper.selectById(itemId);
        if (item == null) {
            throw business("薪资项不存在");
        }
        validateItem(command, itemId);
        applyItem(item, command);
        try {
            itemMapper.updateById(item);
        } catch (DuplicateKeyException exception) {
            throw business("同一账套薪资项编码重复");
        }
        return item;
    }

    private void applyAccount(SalaryAccount account, SalaryAccountCommand command) {
        account.setAccountName(command.accountName());
        account.setDescription(command.description());
        account.setScopeType(command.scopeType());
        try {
            account.setScopeValues(objectMapper.writeValueAsString(command.scopeValues()));
        } catch (JsonProcessingException exception) {
            throw business("薪资账套适用范围无法序列化");
        }
        account.setEffectiveDate(command.effectiveDate());
        account.setStatus(command.status());
        account.setUpdaterId(command.operatorId());
        account.setUpdateTime(LocalDateTime.now());
    }

    private void applyItem(SalaryItem item, SalaryItemCommand command) {
        item.setAccountId(command.accountId());
        item.setItemCode(command.itemCode());
        item.setItemName(command.itemName());
        item.setItemType(command.itemType());
        item.setFormulaExpression(blankToNull(command.formulaExpression()));
        item.setDefaultAmount(command.defaultAmount());
        item.setIsEditable(command.editable());
        item.setSortOrder(command.sortOrder());
        item.setStatus(command.status());
    }

    private void insertItem(SalaryItem item) {
        try {
            itemMapper.insert(item);
        } catch (DuplicateKeyException exception) {
            throw business("同一账套薪资项编码重复");
        }
    }

    private void validateAccount(SalaryAccountCommand command) {
        if (command == null || isBlank(command.accountName()) || command.accountName().length() > 100
                || command.description() != null && command.description().length() > 500
                || !SCOPE_TYPES.contains(command.scopeType()) || command.scopeValues() == null
                || command.scopeValues().isEmpty() || command.scopeValues().stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(command.scopeValues()).size() != command.scopeValues().size()
                || command.effectiveDate() == null || !STATUSES.contains(command.status())
                || command.operatorId() == null) {
            throw business("薪资账套配置不合法");
        }
        if (scopeValidator != null) scopeValidator.validate(command.scopeType(), command.scopeValues());
    }

    private void validateItem(SalaryItemCommand command, Long itemId) {
        if (command == null || command.accountId() == null || isBlank(command.itemCode())
                || !command.itemCode().matches("[A-Z][A-Z0-9_]{0,49}")
                || isBlank(command.itemName()) || command.itemName().length() > 100
                || !ITEM_TYPES.contains(command.itemType()) || command.editable() == null
                || command.sortOrder() == null || command.sortOrder() < 0 || !STATUSES.contains(command.status())) {
            throw business("薪资项配置不合法");
        }
        SalaryAccount account = accountMapper.selectById(command.accountId());
        if (account == null) {
            throw business("薪资账套不存在");
        }
        boolean systemGenerated = Set.of("TAX", "NET").contains(command.itemType());
        boolean hasFormula = !isBlank(command.formulaExpression());
        boolean hasDefault = command.defaultAmount() != null;
        if (systemGenerated) {
            if (hasFormula || hasDefault || Boolean.TRUE.equals(command.editable())) {
                throw business("个税和实发项由系统生成，不允许配置公式、固定金额或人工调整");
            }
        } else {
            if (hasFormula == hasDefault) {
                throw business("应发和扣减项必须且只能配置公式或固定金额之一");
            }
            if (hasFormula) {
                formulaEngine.validate(command.formulaExpression());
            }
        }
    }

    private String blankToNull(String value) {
        return isBlank(value) ? null : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private BusinessException business(String message) {
        return new BusinessException(2_08_001, message);
    }
}
