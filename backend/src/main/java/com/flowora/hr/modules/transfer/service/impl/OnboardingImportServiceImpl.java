package com.flowora.hr.modules.transfer.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService;
import com.flowora.hr.modules.employee.vo.EmployeeTaskVO;
import com.flowora.hr.modules.transfer.dto.CreateOnboardingRequest;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import com.flowora.hr.modules.transfer.service.OnboardingImportService;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OnboardingImportServiceImpl implements OnboardingImportService {
    private static final List<String> HEADERS = List.of("name", "gender", "phone", "email", "idCard", "hireDate", "departmentId", "positionId", "jobLevel", "hireType", "contractType", "probationRatio", "salaryAccountId", "baseSalary");
    private static final Map<String, String> HEADER_ALIASES = Map.ofEntries(
            Map.entry("姓名", "name"), Map.entry("性别", "gender"), Map.entry("手机号", "phone"),
            Map.entry("邮箱", "email"), Map.entry("身份证号", "idCard"), Map.entry("预计入职日期", "hireDate"),
            Map.entry("部门ID", "departmentId"), Map.entry("职位ID", "positionId"), Map.entry("职级", "jobLevel"),
            Map.entry("录用类型", "hireType"), Map.entry("合同类型", "contractType"),
            Map.entry("合同到期日期", "contractExpireDate"), Map.entry("试用期工资比例", "probationRatio"),
            Map.entry("薪资账套ID", "salaryAccountId"), Map.entry("基本工资", "baseSalary"));
    private final EmployeeOnboardingImportTaskService tasks;
    private final TransferApplicationService transfers;
    private final TransferActorProvider actor;
    private final Validator validator;

    @Override
    public EmployeeTaskVO create(MultipartFile file) {
        var handle = tasks.create(file, actor.userId());
        int total = 0;
        int success = 0;
        List<String[]> results = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(file.getBytes()))) {
            Sheet sheet = workbook.getSheetAt(0);
            Map<String, Integer> columns = headers(sheet.getRow(0));
            for (String header : HEADERS) if (!columns.containsKey(header)) throw new IllegalArgumentException("缺少模板列: " + header);
            DataFormatter formatter = new DataFormatter();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                total++;
                try {
                    CreateOnboardingRequest request = request(row, columns, formatter, handle.requestId() + "-" + i);
                    validate(request);
                    var created = transfers.createOnboarding(request);
                    success++;
                    results.add(new String[]{String.valueOf(i + 1), "CREATED", String.valueOf(created.processId()), ""});
                } catch (Exception exception) {
                    results.add(new String[]{String.valueOf(i + 1), "NOT_CREATED", "", publicMessage(exception)});
                }
            }
            tasks.complete(handle, total, success, total - success, resultWorkbook(results), failureSummary(results));
            return tasks.task(handle.taskId(), actor.userId(), false);
        } catch (Exception exception) {
            tasks.fail(handle, publicMessage(exception));
            throw new BusinessException(EmployeeErrorCode.IMPORT_FAILURE, "批量入职处理失败");
        }
    }

    @Override
    public EmployeeTaskVO task(String taskId) {
        return tasks.task(taskId, actor.userId(), actor.hasAuthority("emp-flow:transfer:admin"));
    }

    private CreateOnboardingRequest request(Row row, Map<String, Integer> columns, DataFormatter formatter, String requestId) {
        List<String> missing = HEADERS.stream().filter(key -> text(row, columns, formatter, key) == null).toList();
        if (!missing.isEmpty()) throw new IllegalArgumentException("缺少必填字段: " + String.join(",", missing));
        Integer contractType = integer(row, columns, formatter, "contractType");
        String contractExpireDate = text(row, columns, formatter, "contractExpireDate");
        if (contractType == 1 && contractExpireDate == null) throw new IllegalArgumentException("固定期限合同必须填写 contractExpireDate");
        return new CreateOnboardingRequest(text(row, columns, formatter, "name"), integer(row, columns, formatter, "gender"), text(row, columns, formatter, "phone"), text(row, columns, formatter, "email"), text(row, columns, formatter, "idCard"), date(row, columns, formatter, "hireDate"), lng(row, columns, formatter, "departmentId"), lng(row, columns, formatter, "positionId"), text(row, columns, formatter, "jobLevel"), integer(row, columns, formatter, "hireType"), 3, decimal(row, columns, formatter, "probationRatio"), null, contractType, contractExpireDate == null ? null : date(row, columns, formatter, "contractExpireDate"), lng(row, columns, formatter, "salaryAccountId"), decimal(row, columns, formatter, "baseSalary"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null, null, null, List.of(), "批量导入入职草稿", requestId);
    }

    private void validate(CreateOnboardingRequest request) {
        Set<ConstraintViolation<CreateOnboardingRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) throw new IllegalArgumentException("导入数据不合法: " + violations.iterator().next().getMessage());
    }

    private Map<String, Integer> headers(Row row) {
        Map<String, Integer> result = new HashMap<>();
        if (row != null) for (Cell cell : row) result.put(normalizeHeader(cell.getStringCellValue()), cell.getColumnIndex());
        return result;
    }

    static String normalizeHeader(String header) {
        String value = header == null ? "" : header.trim();
        return HEADER_ALIASES.getOrDefault(value, value);
    }

    private String text(Row row, Map<String, Integer> columns, DataFormatter formatter, String key) {
        Integer index = columns.get(key);
        if (index == null) return null;
        Cell cell = row.getCell(index);
        String value = cell == null ? "" : formatter.formatCellValue(cell).trim();
        return value.isEmpty() ? null : value;
    }

    private LocalDate date(Row row, Map<String, Integer> columns, DataFormatter formatter, String key) {
        Integer index = columns.get(key);
        Cell cell = index == null ? null : row.getCell(index);
        if (cell != null && DateUtil.isCellDateFormatted(cell)) return cell.getLocalDateTimeCellValue().toLocalDate();
        return LocalDate.parse(text(row, columns, formatter, key));
    }

    private Integer integer(Row row, Map<String, Integer> columns, DataFormatter formatter, String key) { return Integer.valueOf(text(row, columns, formatter, key)); }
    private Long lng(Row row, Map<String, Integer> columns, DataFormatter formatter, String key) { return new BigDecimal(text(row, columns, formatter, key)).longValueExact(); }
    private BigDecimal decimal(Row row, Map<String, Integer> columns, DataFormatter formatter, String key) { return new BigDecimal(text(row, columns, formatter, key)); }

    private byte[] resultWorkbook(List<String[]> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("result");
            String[] headers = {"row", "status", "processId", "message"};
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) head.createCell(i).setCellValue(headers[i]);
            for (int i = 0; i < rows.size(); i++) {
                Row row = sheet.createRow(i + 1);
                for (int j = 0; j < rows.get(i).length; j++) row.createCell(j).setCellValue(rows.get(i)[j]);
            }
            workbook.write(output);
            return output.toByteArray();
        }
    }

    private String failureSummary(List<String[]> rows) {
        StringBuilder summary = new StringBuilder();
        int failures = 0;
        for (String[] row : rows) {
            if (!"NOT_CREATED".equals(row[1])) continue;
            failures++;
            String line = "第" + row[0] + "行：" + row[3];
            if (summary.length() + line.length() + 1 > 480) continue;
            if (!summary.isEmpty()) summary.append('\n');
            summary.append(line);
        }
        int included = summary.isEmpty() ? 0 : (int) summary.toString().lines().count();
        if (included < failures) summary.append("\n另有").append(failures - included).append("行失败，请下载完整结果文件。");
        return summary.isEmpty() ? null : summary.toString();
    }

    static String publicMessage(Exception exception) {
        if (exception instanceof BusinessException || exception.getClass() == IllegalArgumentException.class) {
            String value = exception.getMessage() == null ? "导入行处理失败" : exception.getMessage();
            return value.substring(0, Math.min(500, value.length()));
        }
        return "导入行处理失败，请稍后重试";
    }
}
