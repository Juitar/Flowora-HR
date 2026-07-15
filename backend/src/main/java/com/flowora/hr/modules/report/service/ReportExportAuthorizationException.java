package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;

public class ReportExportAuthorizationException extends BusinessException {
    public ReportExportAuthorizationException(String message) {
        super(2_12_002, message);
    }
}
