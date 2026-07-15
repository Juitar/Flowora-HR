package com.flowora.hr.modules.file.service;

import com.flowora.hr.modules.file.dto.BindAttachmentsCommand;
import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;

public interface FileIntegrationApplicationService {
    void bindAttachments(BindAttachmentsCommand command);

    Long storeGeneratedFile(StoreGeneratedFileCommand command);
}
