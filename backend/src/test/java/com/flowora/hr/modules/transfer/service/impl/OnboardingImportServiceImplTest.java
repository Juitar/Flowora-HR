package com.flowora.hr.modules.transfer.service.impl;

import com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService;
import com.flowora.hr.modules.employee.vo.EmployeeTaskVO;
import com.flowora.hr.modules.transfer.dto.CreateOnboardingRequest;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import com.flowora.hr.modules.transfer.vo.TransferCreateResult;
import jakarta.validation.Validation;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OnboardingImportServiceImplTest {
    @Test
    void supportsEveryChineseTemplateHeader() {
        Map<String, String> headers = Map.ofEntries(Map.entry("姓名", "name"), Map.entry("性别", "gender"), Map.entry("手机号", "phone"), Map.entry("邮箱", "email"), Map.entry("身份证号", "idCard"), Map.entry("预计入职日期", "hireDate"), Map.entry("部门ID", "departmentId"), Map.entry("职位ID", "positionId"), Map.entry("职级", "jobLevel"), Map.entry("录用类型", "hireType"), Map.entry("合同类型", "contractType"), Map.entry("合同到期日期", "contractExpireDate"), Map.entry("试用期工资比例", "probationRatio"), Map.entry("薪资账套ID", "salaryAccountId"), Map.entry("基本工资", "baseSalary"));
        headers.forEach((header, key) -> assertThat(OnboardingImportServiceImpl.normalizeHeader(header)).isEqualTo(key));
    }

    @Test
    void importsExcelNumericDateAsLocalDate() throws Exception {
        EmployeeOnboardingImportTaskService tasks = mock(EmployeeOnboardingImportTaskService.class);
        TransferApplicationService transfers = mock(TransferApplicationService.class);
        TransferActorProvider actor = mock(TransferActorProvider.class);
        when(actor.userId()).thenReturn(7L);
        when(tasks.create(any(), eq(7L))).thenReturn(new EmployeeOnboardingImportTaskService.Handle(1L, "task", "req", 7L));
        when(tasks.task("task", 7L, false)).thenReturn(new EmployeeTaskVO("task", "SUCCESS", 1, 1, 0, 2L, null, null));
        when(transfers.createOnboarding(any())).thenReturn(new TransferCreateResult(9L, "NO", 0, "DRAFT", null, 0, false));
        OnboardingImportServiceImpl service = new OnboardingImportServiceImpl(tasks, transfers, actor, Validation.buildDefaultValidatorFactory().getValidator());
        LocalDate hireDate = LocalDate.now().plusDays(1);
        service.create(file(hireDate, 1));
        ArgumentCaptor<CreateOnboardingRequest> request = ArgumentCaptor.forClass(CreateOnboardingRequest.class);
        verify(transfers).createOnboarding(request.capture());
        assertThat(request.getValue().expectedHireDate()).isEqualTo(hireDate);
    }

    @Test
    void rejectsInvalidDtoRowWithoutCreatingDraft() throws Exception {
        EmployeeOnboardingImportTaskService tasks = mock(EmployeeOnboardingImportTaskService.class);
        TransferApplicationService transfers = mock(TransferApplicationService.class);
        TransferActorProvider actor = mock(TransferActorProvider.class);
        when(actor.userId()).thenReturn(7L);
        when(tasks.create(any(), eq(7L))).thenReturn(new EmployeeOnboardingImportTaskService.Handle(1L, "task", "req", 7L));
        when(tasks.task("task", 7L, false)).thenReturn(new EmployeeTaskVO("task", "FAILED", 1, 0, 1, 2L, null, "invalid"));
        OnboardingImportServiceImpl service = new OnboardingImportServiceImpl(tasks, transfers, actor, Validation.buildDefaultValidatorFactory().getValidator());
        service.create(file(LocalDate.now().plusDays(1), 3));
        verify(transfers, never()).createOnboarding(any());
        verify(tasks).complete(any(), eq(1), eq(0), eq(1), any(), any());
    }

    @Test
    void doesNotExposeUnexpectedExceptionMessages() {
        assertThat(OnboardingImportServiceImpl.publicMessage(new IllegalStateException("jdbc password=secret"))).isEqualTo("导入行处理失败，请稍后重试");
    }

    private MockMultipartFile file(LocalDate date, int gender) throws Exception {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet();
            String[] headers = {"name", "gender", "phone", "email", "idCard", "hireDate", "departmentId", "positionId", "jobLevel", "hireType", "contractType", "probationRatio", "salaryAccountId", "baseSalary"};
            var head = sheet.createRow(0); for (int i = 0; i < headers.length; i++) head.createCell(i).setCellValue(headers[i]);
            var row = sheet.createRow(1); String[] values = {"A", String.valueOf(gender), "13800138000", "a@example.com", "11010519491231002X", "", "1", "2", "P1", "1", "2", "0.8", "3", "100"};
            for (int i = 0; i < values.length; i++) if (i != 5) row.createCell(i).setCellValue(values[i]);
            var dateCell = row.createCell(5); dateCell.setCellValue(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
            CellStyle style = workbook.createCellStyle(); style.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat("yyyy/mm/dd")); dateCell.setCellStyle(style);
            workbook.write(output); return new MockMultipartFile("file", "import.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", output.toByteArray());
        }
    }
}
