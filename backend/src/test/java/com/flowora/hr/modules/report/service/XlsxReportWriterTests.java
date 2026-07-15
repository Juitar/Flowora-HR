package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XlsxReportWriterTests {
    private final XlsxReportWriter writer = new XlsxReportWriter();

    @Test
    void writesRealXlsxAndEscapesFormulaInjection() throws Exception {
        byte[] content = writer.write("考勤/月报", List.of("员工", "金额"),
                List.of(List.of("=HYPERLINK(\"bad\")", new BigDecimal("12.50"))));

        assertTrue(content.length > 0);
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            var sheet = workbook.getSheetAt(0);
            assertEquals("考勤 月报", sheet.getSheetName());
            assertEquals("'=HYPERLINK(\"bad\")", sheet.getRow(1).getCell(0).getStringCellValue());
            assertEquals(12.50, sheet.getRow(1).getCell(1).getNumericCellValue());
        }
    }

    @Test
    void rejectsRowsWithUnexpectedColumnCount() {
        assertThrows(BusinessException.class,
                () -> writer.write("报表", List.of("A", "B"), List.of(List.of("only-one"))));
    }
}
