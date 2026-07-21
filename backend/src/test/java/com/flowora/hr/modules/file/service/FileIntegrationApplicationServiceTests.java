package com.flowora.hr.modules.file.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.file.dto.BindAttachmentsCommand;
import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;
import com.flowora.hr.modules.file.entity.FileAttachment;
import com.flowora.hr.modules.file.mapper.FileAttachmentMapper;
import com.flowora.hr.modules.file.service.impl.FileIntegrationApplicationServiceImpl;
import io.minio.MinioClient;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileIntegrationApplicationServiceTests {
    @Test
    void bindsAvailableAttachmentsAndReplaysTheSameBinding() {
        MinioClient minio = mock(MinioClient.class);
        FileAttachmentMapper mapper = mock(FileAttachmentMapper.class);
        FileAttachment attachment = attachment(10L, null, null);
        when(mapper.selectById(10L)).thenReturn(attachment);
        when(mapper.updateById(attachment)).thenReturn(1);
        FileIntegrationApplicationService service = service(minio, mapper);

        BindAttachmentsCommand command = new BindAttachmentsCommand(
                List.of(10L), "ONBOARDING_MATERIAL", 20L, "bind-20");
        service.bindAttachments(command);
        service.bindAttachments(command);

        assertThat(attachment.getBusinessType()).isEqualTo("ONBOARDING_MATERIAL");
        assertThat(attachment.getBusinessId()).isEqualTo(20L);
        verify(mapper).updateById(attachment);
    }

    @Test
    void rejectsGeneratedFileRequestIdReusedForDifferentContent() {
        MinioClient minio = mock(MinioClient.class);
        FileAttachmentMapper mapper = mock(FileAttachmentMapper.class);
        FileAttachment existing = attachment(10L, "REPORT_EXPORT", 20L);
        existing.setRequestId("export-20");
        existing.setUploadUserId(30L);
        existing.setFileHash("different");
        when(mapper.selectOne(any())).thenReturn(existing);
        FileIntegrationApplicationService service = service(minio, mapper);

        assertThatThrownBy(() -> service.storeGeneratedFile(new StoreGeneratedFileCommand(
                "report.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "content".getBytes(StandardCharsets.UTF_8), "REPORT_EXPORT", 20L, 30L, "export-20")))
                .isInstanceOf(BusinessException.class);
    }

    private FileIntegrationApplicationService service(MinioClient minio, FileAttachmentMapper mapper) {
        return new FileIntegrationApplicationServiceImpl(minio, mapper, "flowora-files");
    }

    private FileAttachment attachment(Long id, String type, Long businessId) {
        FileAttachment attachment = new FileAttachment();
        attachment.setId(id);
        attachment.setBusinessType(type);
        attachment.setBusinessId(businessId);
        attachment.setFileStatus("AVAILABLE");
        attachment.setIsDeleted(0);
        return attachment;
    }
}
