package com.flowora.hr.modules.employee.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoProperties;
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
import com.flowora.hr.modules.employee.service.impl.EmployeeBankPaymentQueryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeBankPaymentQueryServiceImplTest {
    @Mock private EmployeeMapper employeeMapper;
    @Mock private EmployeePersonalInfoMapper personalInfoMapper;
    @Mock private EmployeeWorkInfoMapper workInfoMapper;
    @Mock private EmployeeSalaryInfoMapper salaryInfoMapper;
    @Mock private EmployeeAccessGateway accessGateway;
    @Mock private EmployeeExternalGateway externalGateway;

    private EmployeeCryptoService cryptoService;
    private EmployeeBankPaymentQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        cryptoService = new EmployeeCryptoService(new EmployeeCryptoProperties("bank-payment-test-key"));
        service = new EmployeeBankPaymentQueryServiceImpl(employeeMapper, personalInfoMapper, workInfoMapper,
                salaryInfoMapper, accessGateway, externalGateway, cryptoService);
    }

    @Test
    void returnsOnlyRequestedAuthorizedEmployeesAndAuditsWithoutBankAccount() {
        LocalDate effectiveDate = LocalDate.now().plusDays(1);
        when(accessGateway.resolve("report:salary:export", null)).thenReturn(
                new EmployeeAccessContext(true, false, null, Set.of(10L), Set.of(), Set.of(), false, false, 99L));
        when(employeeMapper.selectBatchIds(anyCollection())).thenReturn(List.of(employee(1L, "E001"), employee(2L, "E002")));
        when(personalInfoMapper.selectList(any(Wrapper.class))).thenReturn(List.of(personal(1L, "Alice"), personal(2L, "Bob")));
        when(workInfoMapper.selectList(any(Wrapper.class))).thenReturn(List.of(work(1L, 10L), work(2L, 20L)));
        when(salaryInfoMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                salary(1L, cryptoService.encrypt("6222021234561234"), "Bank A"),
                salary(2L, cryptoService.encrypt("6222029999999999"), "Bank B")));

        var result = service.query(new BankPaymentEmployeeBatchQuery(
                List.of(1L, 2L, 1L), YearMonth.from(effectiveDate), effectiveDate, "request-1"));

        assertThat(result.records()).hasSize(1);
        assertThat(result.records().getFirst().getEmployeeId()).isEqualTo(1L);
        assertThat(result.records().getFirst().getBankAccount()).isEqualTo("6222021234561234");
        assertThat(result.records().getFirst().toString()).doesNotContain("6222021234561234");
        assertThat(result.missingEmployees()).containsExactly(
                new com.flowora.hr.modules.employee.vo.MissingBankPaymentEmployee(
                        2L, BankPaymentMissingReason.NOT_FOUND_OR_NOT_ACCESSIBLE));

        ArgumentCaptor<String> detail = ArgumentCaptor.forClass(String.class);
        verify(externalGateway).audit(eq("SALARY_BANK_PAYMENT_EXPORT_ACCESS"), eq(null), detail.capture());
        assertThat(detail.getValue())
                .contains("requestId=request-1", "requestedCount=2", "returnedCount=1", "missingCount=1")
                .doesNotContain("6222021234561234");
    }

    @Test
    void reportsEveryIncompleteEmployeeWithoutDecryptingOrLeakingData() {
        LocalDate effectiveDate = LocalDate.now();
        when(accessGateway.resolve("report:salary:export", null)).thenReturn(
                new EmployeeAccessContext(true, true, null, Set.of(), Set.of(), Set.of(), false, false, 99L));
        when(employeeMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                employee(2L, null), employee(3L, "E003"), employee(4L, "E004"), employee(5L, "E005")));
        when(personalInfoMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                personal(2L, "Bob"), personal(3L, "Carol"), personal(4L, "Dan"), personal(5L, "Eve")));
        when(workInfoMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(salaryInfoMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                salary(4L, null, "Bank A"), salary(5L, cryptoService.encrypt("6222021234561234"), null)));

        var result = service.query(new BankPaymentEmployeeBatchQuery(
                List.of(1L, 2L, 3L, 4L, 5L), YearMonth.from(effectiveDate), effectiveDate, "request-2"));

        assertThat(result.records()).isEmpty();
        assertThat(result.missingEmployees()).extracting(item -> item.reason()).containsExactly(
                BankPaymentMissingReason.NOT_FOUND_OR_NOT_ACCESSIBLE,
                BankPaymentMissingReason.EMPLOYEE_PROFILE_INCOMPLETE,
                BankPaymentMissingReason.NO_EFFECTIVE_BANK_PROFILE,
                BankPaymentMissingReason.BANK_ACCOUNT_MISSING,
                BankPaymentMissingReason.BANK_NAME_MISSING);
    }

    @Test
    void rejectsDeniedAccessBeforeReadingEmployeeData() {
        when(accessGateway.resolve("report:salary:export", null)).thenReturn(
                new EmployeeAccessContext(false, false, null, Set.of(), Set.of(), Set.of(), false, false, 99L));
        LocalDate effectiveDate = LocalDate.now();

        assertThatThrownBy(() -> service.query(new BankPaymentEmployeeBatchQuery(
                List.of(1L), YearMonth.from(effectiveDate), effectiveDate, "request-3")))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(EmployeeErrorCode.ACCESS_FORBIDDEN);

        verify(employeeMapper, never()).selectBatchIds(anyCollection());
        verify(externalGateway, never()).audit(any(), any(), any());
    }

    @Test
    void rejectsPastEffectiveDate() {
        LocalDate effectiveDate = LocalDate.now().minusDays(1);

        assertThatThrownBy(() -> service.query(new BankPaymentEmployeeBatchQuery(
                List.of(1L), YearMonth.from(effectiveDate), effectiveDate, "request-4")))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(EmployeeErrorCode.EFFECTIVE_DATE_INVALID);

        verify(accessGateway, never()).resolve(any(), any());
    }

    private Employee employee(Long id, String employeeNo) {
        Employee value = new Employee();
        value.setId(id);
        value.setEmployeeNo(employeeNo);
        return value;
    }

    private EmployeePersonalInfo personal(Long employeeId, String name) {
        EmployeePersonalInfo value = new EmployeePersonalInfo();
        value.setEmployeeId(employeeId);
        value.setName(name);
        return value;
    }

    private EmployeeWorkInfo work(Long employeeId, Long departmentId) {
        EmployeeWorkInfo value = new EmployeeWorkInfo();
        value.setEmployeeId(employeeId);
        value.setDepartmentId(departmentId);
        return value;
    }

    private EmployeeSalaryInfo salary(Long employeeId, String bankAccount, String bankName) {
        EmployeeSalaryInfo value = new EmployeeSalaryInfo();
        value.setEmployeeId(employeeId);
        value.setBankAccount(bankAccount);
        value.setBankName(bankName);
        return value;
    }
}
