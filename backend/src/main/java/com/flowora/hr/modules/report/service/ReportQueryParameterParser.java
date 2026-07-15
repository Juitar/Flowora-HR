package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Component
public class ReportQueryParameterParser {
    public String month(Map<String, Object> params) {
        Object value = params.containsKey("summaryMonth") ? params.get("summaryMonth")
                : params.containsKey("salaryMonth") ? params.get("salaryMonth") : params.get("month");
        try {
            return YearMonth.parse(String.valueOf(value)).toString();
        } catch (DateTimeParseException | NullPointerException exception) {
            throw invalid("报表统计月份格式不合法");
        }
    }

    public List<Long> employeeIds(Map<String, Object> params) {
        Object value = params.get("employeeIds");
        if (!(value instanceof List<?> values) || values.isEmpty()) {
            throw invalid("报表导出必须固化非空员工数据范围");
        }
        List<Long> result = new ArrayList<>();
        for (Object item : values) {
            if (!(item instanceof Number number) || number.longValue() <= 0) {
                throw invalid("报表员工数据范围不合法");
            }
            result.add(number.longValue());
        }
        if (new LinkedHashSet<>(result).size() != result.size()) {
            throw invalid("报表员工数据范围不能重复");
        }
        return List.copyOf(result);
    }

    public List<Long> departmentIds(Map<String, Object> params) {
        Object value = params.get("departmentIds");
        if (!(value instanceof List<?> values)) {
            throw invalid("报表导出必须固化部门数据范围");
        }
        List<Long> result = new ArrayList<>();
        for (Object item : values) {
            if (!(item instanceof Number number) || number.longValue() <= 0) {
                throw invalid("报表部门数据范围不合法");
            }
            result.add(number.longValue());
        }
        if (new LinkedHashSet<>(result).size() != result.size()) {
            throw invalid("报表部门数据范围不能重复");
        }
        return List.copyOf(result);
    }

    public String caliber(Map<String, Object> params) {
        String value = String.valueOf(params.get("caliber"));
        if (!List.of("ESTIMATED", "ACTUAL").contains(value)) {
            throw invalid("薪资成本口径不合法");
        }
        return value;
    }

    public LocalDate paymentDate(Map<String, Object> params) {
        Object value = params.get("paymentDate");
        try {
            return LocalDate.parse(String.valueOf(value));
        } catch (DateTimeParseException | NullPointerException exception) {
            throw invalid("银行代发日期格式不合法");
        }
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_12_002, message);
    }
}
