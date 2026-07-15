package com.flowora.hr.modules.report.integration;

public interface ReportFileGateway {
    Long uploadAndBind(String fileName, String contentType, byte[] content,
                       String businessType, Long businessId, Long operatorId, String requestId);
}
