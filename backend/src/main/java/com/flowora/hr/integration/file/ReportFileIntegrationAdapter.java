package com.flowora.hr.integration.file;

import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;
import com.flowora.hr.modules.file.service.FileIntegrationApplicationService;
import com.flowora.hr.modules.report.integration.ReportFileGateway;
import org.springframework.stereotype.Component;

@Component
public class ReportFileIntegrationAdapter implements ReportFileGateway {
    private final FileIntegrationApplicationService files;

    public ReportFileIntegrationAdapter(FileIntegrationApplicationService files) {
        this.files = files;
    }

    @Override
    public Long uploadAndBind(String fileName, String contentType, byte[] content, String businessType,
                              Long businessId, Long operatorId, String requestId) {
        return files.storeGeneratedFile(new StoreGeneratedFileCommand(
                fileName, contentType, content, businessType, businessId, operatorId, requestId));
    }
}
