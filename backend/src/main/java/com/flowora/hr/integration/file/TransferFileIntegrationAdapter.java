package com.flowora.hr.integration.file;

import com.flowora.hr.modules.file.dto.BindAttachmentsCommand;
import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;
import com.flowora.hr.modules.file.service.FileIntegrationApplicationService;
import com.flowora.hr.modules.transfer.integration.TransferAttachmentGateway;
import org.springframework.stereotype.Component;

import java.util.Collection;

@Component
public class TransferFileIntegrationAdapter implements TransferAttachmentGateway {
    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final FileIntegrationApplicationService files;

    public TransferFileIntegrationAdapter(FileIntegrationApplicationService files) {
        this.files = files;
    }

    @Override
    public void bind(Collection<Long> attachmentIds, String businessType, Long businessId, String requestId) {
        if (attachmentIds == null || attachmentIds.isEmpty()) return;
        files.bindAttachments(new BindAttachmentsCommand(attachmentIds, businessType, businessId, requestId));
    }

    @Override
    public Long storeExport(String fileName, byte[] content, Long taskId, Long operatorId, String requestId) {
        return files.storeGeneratedFile(new StoreGeneratedFileCommand(
                fileName, XLSX_CONTENT_TYPE, content, "EMPLOYEE_FLOW_EXPORT", taskId, operatorId, requestId));
    }
}
