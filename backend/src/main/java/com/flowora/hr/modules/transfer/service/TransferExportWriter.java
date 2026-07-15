package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.modules.transfer.vo.TransferListItemVO;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Component
public class TransferExportWriter {
    public byte[] write(List<TransferListItemVO> records) {
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("异动流程");
            String[] headers = {"processNo", "transferType", "employeeNo", "targetEmployeeName", "status",
                    "effectStatus", "createTime", "updateTime"};
            var header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);
            int rowNumber = 1;
            for (TransferListItemVO item : records) {
                var row = sheet.createRow(rowNumber++);
                String[] values = {item.processNo(), item.transferType(), item.employeeNo(), item.targetEmployeeName(),
                        item.statusDesc(), item.effectStatus(), String.valueOf(item.createTime()), String.valueOf(item.updateTime())};
                for (int i = 0; i < values.length; i++) row.createCell(i).setCellValue(values[i] == null ? "" : values[i]);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("异动流程导出文件生成失败", ex);
        }
    }
}
