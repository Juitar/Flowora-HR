package com.flowora.hr.modules.transfer.service.impl;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OnboardingImportServiceImplTest {
    @Test
    void supportsEveryChineseTemplateHeader() {
        Map<String, String> headers = Map.ofEntries(
                Map.entry("姓名", "name"), Map.entry("性别", "gender"), Map.entry("手机号", "phone"),
                Map.entry("邮箱", "email"), Map.entry("身份证号", "idCard"), Map.entry("预计入职日期", "hireDate"),
                Map.entry("部门ID", "departmentId"), Map.entry("职位ID", "positionId"), Map.entry("职级", "jobLevel"),
                Map.entry("录用类型", "hireType"), Map.entry("合同类型", "contractType"),
                Map.entry("合同到期日期", "contractExpireDate"), Map.entry("试用期工资比例", "probationRatio"),
                Map.entry("薪资账套ID", "salaryAccountId"), Map.entry("基本工资", "baseSalary"));
        headers.forEach((header, key) -> assertThat(OnboardingImportServiceImpl.normalizeHeader(header)).isEqualTo(key));
        assertThat(OnboardingImportServiceImpl.normalizeHeader(" positionId ")).isEqualTo("positionId");
    }

    @Test
    void doesNotExposeUnexpectedExceptionMessages() {
        assertThat(OnboardingImportServiceImpl.publicMessage(new IllegalStateException("jdbc password=secret")))
                .isEqualTo("导入行处理失败，请稍后重试");
    }
}
