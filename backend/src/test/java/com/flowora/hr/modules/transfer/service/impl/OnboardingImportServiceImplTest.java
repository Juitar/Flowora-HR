package com.flowora.hr.modules.transfer.service.impl;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OnboardingImportServiceImplTest {
    @Test
    void supportsChineseAndLegacyEnglishHeaders() {
        assertThat(OnboardingImportServiceImpl.normalizeHeader("姓名")).isEqualTo("name");
        assertThat(OnboardingImportServiceImpl.normalizeHeader("预计入职日期")).isEqualTo("hireDate");
        assertThat(OnboardingImportServiceImpl.normalizeHeader("合同到期日期")).isEqualTo("contractExpireDate");
        assertThat(OnboardingImportServiceImpl.normalizeHeader(" positionId ")).isEqualTo("positionId");
    }
}
