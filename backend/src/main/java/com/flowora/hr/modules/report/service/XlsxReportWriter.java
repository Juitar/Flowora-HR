package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class XlsxReportWriter {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public byte[] write(String sheetName, List<String> headers, List<? extends List<?>> rows) {
        if (sheetName == null || sheetName.isBlank() || headers == null || headers.isEmpty() || rows == null) {
            throw new BusinessException(2_12_002, "XLSX 报表结构不完整");
        }
        for (List<?> values : rows) {
            if (values == null || values.size() != headers.size()) {
                throw new BusinessException(2_12_002, "XLSX 报表行列数量不一致");
            }
        }
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            workbook.setCompressTempFiles(true);
            Sheet sheet = workbook.createSheet(WorkbookUtil.createSafeSheetName(sheetName));
            writeHeader(workbook, sheet, headers);
            int rowIndex = 1;
            for (List<?> values : rows) {
                Row row = sheet.createRow(rowIndex++);
                for (int column = 0; column < values.size(); column++) {
                    writeValue(row.createCell(column), values.get(column));
                }
            }
            for (int column = 0; column < headers.size(); column++) {
                sheet.setColumnWidth(column, Math.min(40, Math.max(12, headers.get(column).length() + 4)) * 256);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new BusinessException(2_12_001, "XLSX 报表生成失败");
        }
    }

    private void writeHeader(SXSSFWorkbook workbook, Sheet sheet, List<String> headers) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        var font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        Row row = sheet.createRow(0);
        for (int column = 0; column < headers.size(); column++) {
            Cell cell = row.createCell(column);
            cell.setCellValue(headers.get(column));
            cell.setCellStyle(style);
        }
    }

    private void writeValue(Cell cell, Object value) {
        if (value == null) {
            cell.setBlank();
        } else if (value instanceof BigDecimal decimal) {
            cell.setCellValue(decimal.doubleValue());
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else if (value instanceof Boolean bool) {
            cell.setCellValue(bool);
        } else if (value instanceof LocalDate date) {
            cell.setCellValue(date.toString());
        } else if (value instanceof LocalDateTime dateTime) {
            cell.setCellValue(DATE_TIME.format(dateTime));
        } else {
            cell.setCellValue(escapeFormula(String.valueOf(value)));
        }
    }

    private String escapeFormula(String value) {
        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) {
            return "'" + value;
        }
        return value;
    }
}
