package com.flowora.hr.integration.file;

import com.flowora.hr.modules.file.dto.BindAttachmentsCommand;
import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;
import com.flowora.hr.modules.file.service.FileIntegrationApplicationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileIntegrationAdaptersTests {
    @Test
    void mapsTransferBindingAndExport() {
        FileIntegrationApplicationService files = mock(FileIntegrationApplicationService.class);
        when(files.storeGeneratedFile(any(StoreGeneratedFileCommand.class))).thenReturn(88L);
        TransferFileIntegrationAdapter adapter = new TransferFileIntegrationAdapter(files);

        adapter.bind(List.of(10L, 11L), "ONBOARDING_MATERIAL", 20L, "bind-20");
        Long fileId = adapter.storeExport("transfers.xlsx", bytes(), 30L, 40L, "export-30");

        verify(files).bindAttachments(new BindAttachmentsCommand(
                List.of(10L, 11L), "ONBOARDING_MATERIAL", 20L, "bind-20"));
        ArgumentCaptor<StoreGeneratedFileCommand> command =
                ArgumentCaptor.forClass(StoreGeneratedFileCommand.class);
        verify(files).storeGeneratedFile(command.capture());
        assertThat(command.getValue().businessType()).isEqualTo("EMPLOYEE_FLOW_EXPORT");
        assertThat(command.getValue().businessId()).isEqualTo(30L);
        assertThat(fileId).isEqualTo(88L);
    }

    @Test
    void mapsReportExportWithoutChangingItsBusinessOwnership() {
        FileIntegrationApplicationService files = mock(FileIntegrationApplicationService.class);
        when(files.storeGeneratedFile(any(StoreGeneratedFileCommand.class))).thenReturn(99L);
        ReportFileIntegrationAdapter adapter = new ReportFileIntegrationAdapter(files);

        Long fileId = adapter.uploadAndBind("report.xlsx", "application/xlsx", bytes(),
                "REPORT_EXPORT", 50L, 60L, "report-50");

        ArgumentCaptor<StoreGeneratedFileCommand> command =
                ArgumentCaptor.forClass(StoreGeneratedFileCommand.class);
        verify(files).storeGeneratedFile(command.capture());
        assertThat(command.getValue().fileName()).isEqualTo("report.xlsx");
        assertThat(command.getValue().businessType()).isEqualTo("REPORT_EXPORT");
        assertThat(command.getValue().businessId()).isEqualTo(50L);
        assertThat(fileId).isEqualTo(99L);
    }

    private byte[] bytes() {
        return "xlsx".getBytes(StandardCharsets.UTF_8);
    }
}
