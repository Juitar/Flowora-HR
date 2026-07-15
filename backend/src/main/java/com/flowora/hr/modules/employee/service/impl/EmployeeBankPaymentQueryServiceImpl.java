package com.flowora.hr.modules.employee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.dto.BankPaymentEmployeeBatchQuery;
import com.flowora.hr.modules.employee.entity.Employee;
import com.flowora.hr.modules.employee.entity.EmployeePersonalInfo;
import com.flowora.hr.modules.employee.entity.EmployeeSalaryInfo;
import com.flowora.hr.modules.employee.entity.EmployeeWorkInfo;
import com.flowora.hr.modules.employee.enums.BankPaymentMissingReason;
import com.flowora.hr.modules.employee.integration.EmployeeAccessContext;
import com.flowora.hr.modules.employee.integration.EmployeeAccessGateway;
import com.flowora.hr.modules.employee.integration.EmployeeExternalGateway;
import com.flowora.hr.modules.employee.mapper.EmployeeMapper;
import com.flowora.hr.modules.employee.mapper.EmployeePersonalInfoMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeSalaryInfoMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkInfoMapper;
import com.flowora.hr.modules.employee.service.EmployeeBankPaymentQueryService;
import com.flowora.hr.modules.employee.vo.BankPaymentEmployeeBatchResult;
import com.flowora.hr.modules.employee.vo.BankPaymentEmployeeInfo;
import com.flowora.hr.modules.employee.vo.MissingBankPaymentEmployee;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmployeeBankPaymentQueryServiceImpl implements EmployeeBankPaymentQueryService {
    private static final String PERMISSION = "report:salary:export";
    private static final int MAX_BATCH_SIZE = 500;

    private final EmployeeMapper employeeMapper;
    private final EmployeePersonalInfoMapper personalInfoMapper;
    private final EmployeeWorkInfoMapper workInfoMapper;
    private final EmployeeSalaryInfoMapper salaryInfoMapper;
    private final EmployeeAccessGateway accessGateway;
    private final EmployeeExternalGateway externalGateway;
    private final EmployeeCryptoService cryptoService;

    @Override
    @PreAuthorize("hasAuthority('report:salary:export')")
    public BankPaymentEmployeeBatchResult query(BankPaymentEmployeeBatchQuery query) {
        validate(query);
        EmployeeAccessContext access = accessGateway.resolve(PERMISSION, null);
        requireAccess(access);

        List<Long> requestedIds = new ArrayList<>(new LinkedHashSet<>(query.employeeIds()));
        LocalDate effectiveDate = query.effectiveDate();
        Map<Long, Employee> employees = index(employeeMapper.selectBatchIds(requestedIds), Employee::getId);
        Map<Long, EmployeePersonalInfo> personalInfos = index(personalInfoMapper.selectList(
                new LambdaQueryWrapper<EmployeePersonalInfo>()
                        .in(EmployeePersonalInfo::getEmployeeId, requestedIds)), EmployeePersonalInfo::getEmployeeId);
        Map<Long, EmployeeWorkInfo> workInfos = index(workInfoMapper.selectList(
                new LambdaQueryWrapper<EmployeeWorkInfo>()
                        .in(EmployeeWorkInfo::getEmployeeId, requestedIds)
                        .le(EmployeeWorkInfo::getEffectiveStartDate, effectiveDate)
                        .and(wrapper -> wrapper.isNull(EmployeeWorkInfo::getEffectiveEndDate)
                                .or().ge(EmployeeWorkInfo::getEffectiveEndDate, effectiveDate))), EmployeeWorkInfo::getEmployeeId);
        Map<Long, EmployeeSalaryInfo> salaryInfos = index(salaryInfoMapper.selectList(
                new LambdaQueryWrapper<EmployeeSalaryInfo>()
                        .in(EmployeeSalaryInfo::getEmployeeId, requestedIds)
                        .le(EmployeeSalaryInfo::getEffectiveStartDate, effectiveDate)
                        .and(wrapper -> wrapper.isNull(EmployeeSalaryInfo::getEffectiveEndDate)
                                .or().ge(EmployeeSalaryInfo::getEffectiveEndDate, effectiveDate))), EmployeeSalaryInfo::getEmployeeId);

        List<BankPaymentEmployeeInfo> records = new ArrayList<>();
        List<MissingBankPaymentEmployee> missing = new ArrayList<>();
        for (Long employeeId : requestedIds) {
            Employee employee = employees.get(employeeId);
            EmployeeWorkInfo workInfo = workInfos.get(employeeId);
            if (employee == null || !canAccess(employeeId, workInfo, access)) {
                missing.add(missing(employeeId, BankPaymentMissingReason.NOT_FOUND_OR_NOT_ACCESSIBLE));
                continue;
            }
            EmployeePersonalInfo personalInfo = personalInfos.get(employeeId);
            if (personalInfo == null || !StringUtils.hasText(employee.getEmployeeNo())
                    || !StringUtils.hasText(personalInfo.getName())) {
                missing.add(missing(employeeId, BankPaymentMissingReason.EMPLOYEE_PROFILE_INCOMPLETE));
                continue;
            }
            EmployeeSalaryInfo salaryInfo = salaryInfos.get(employeeId);
            if (salaryInfo == null) {
                missing.add(missing(employeeId, BankPaymentMissingReason.NO_EFFECTIVE_BANK_PROFILE));
                continue;
            }
            if (!StringUtils.hasText(salaryInfo.getBankAccount())) {
                missing.add(missing(employeeId, BankPaymentMissingReason.BANK_ACCOUNT_MISSING));
                continue;
            }
            if (!StringUtils.hasText(salaryInfo.getBankName())) {
                missing.add(missing(employeeId, BankPaymentMissingReason.BANK_NAME_MISSING));
                continue;
            }
            records.add(new BankPaymentEmployeeInfo(employeeId, employee.getEmployeeNo(), personalInfo.getName(),
                    cryptoService.decrypt(salaryInfo.getBankAccount()), salaryInfo.getBankName()));
        }

        audit(query, access, requestedIds.size(), records.size(), missing.size());
        return new BankPaymentEmployeeBatchResult(List.copyOf(records), List.copyOf(missing));
    }

    private void validate(BankPaymentEmployeeBatchQuery query) {
        if (query == null || query.employeeIds() == null || query.employeeIds().isEmpty()
                || query.employeeIds().size() > MAX_BATCH_SIZE || query.employeeIds().stream().anyMatch(Objects::isNull)
                || query.salaryMonth() == null || query.effectiveDate() == null
                || !StringUtils.hasText(query.requestId())) {
            throw new BusinessException(EmployeeErrorCode.ENUM_INVALID, "银行代发员工查询参数无效");
        }
        if (query.effectiveDate().isBefore(LocalDate.now())) {
            throw new BusinessException(EmployeeErrorCode.EFFECTIVE_DATE_INVALID, "仅支持查询当前及未来生效的银行代发资料");
        }
    }

    private void requireAccess(EmployeeAccessContext access) {
        if (access == null || !access.allowed()) {
            throw new BusinessException(EmployeeErrorCode.ACCESS_FORBIDDEN, "无权查询银行代发员工资料");
        }
    }

    private boolean canAccess(Long employeeId, EmployeeWorkInfo workInfo, EmployeeAccessContext access) {
        if (access.all()) {
            return true;
        }
        if (access.selfEmployeeId() != null) {
            return access.selfEmployeeId().equals(employeeId);
        }
        Set<Long> departments = access.departmentIds() == null ? Set.of() : access.departmentIds();
        return workInfo != null && departments.contains(workInfo.getDepartmentId());
    }

    private void audit(BankPaymentEmployeeBatchQuery query, EmployeeAccessContext access,
                       int requestedCount, int returnedCount, int missingCount) {
        String detail = "requestId=" + query.requestId()
                + ",salaryMonth=" + query.salaryMonth()
                + ",effectiveDate=" + query.effectiveDate()
                + ",requestedCount=" + requestedCount
                + ",returnedCount=" + returnedCount
                + ",missingCount=" + missingCount
                + ",operatorId=" + access.operatorId();
        externalGateway.audit("SALARY_BANK_PAYMENT_EXPORT_ACCESS", null, detail);
    }

    private MissingBankPaymentEmployee missing(Long employeeId, BankPaymentMissingReason reason) {
        return new MissingBankPaymentEmployee(employeeId, reason);
    }

    private <T> Map<Long, T> index(Collection<T> values, Function<T, Long> idExtractor) {
        return values.stream().collect(Collectors.toMap(idExtractor, Function.identity(), (first, ignored) -> first));
    }
}
