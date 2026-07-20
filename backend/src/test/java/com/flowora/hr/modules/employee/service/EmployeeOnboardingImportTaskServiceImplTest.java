package com.flowora.hr.modules.employee.service;

import com.flowora.hr.modules.employee.entity.EmployeeIoTask;
import com.flowora.hr.modules.employee.mapper.EmployeeIoTaskMapper;
import com.flowora.hr.modules.employee.service.impl.EmployeeOnboardingImportTaskServiceImpl;
import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;
import com.flowora.hr.modules.file.service.FileIntegrationApplicationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmployeeOnboardingImportTaskServiceImplTest {
    @Test
    void storesSourceAndResultThroughTheFileApplicationService() {
        EmployeeIoTaskMapper tasks = mock(EmployeeIoTaskMapper.class);
        FileIntegrationApplicationService files = mock(FileIntegrationApplicationService.class);
        when(files.storeGeneratedFile(any())).thenReturn(71L, 72L);
        doAnswer(invocation -> { ((EmployeeIoTask) invocation.getArgument(0)).setId(21L); return 1; }).when(tasks).insert(any(EmployeeIoTask.class));
        EmployeeOnboardingImportTaskServiceImpl service = new EmployeeOnboardingImportTaskServiceImpl(tasks, files);
        var handle = service.create(new MockMultipartFile("file", "onboarding.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", new byte[]{1, 2}), 9L);
        EmployeeIoTask task = new EmployeeIoTask(); task.setId(handle.id());
        when(tasks.selectById(handle.id())).thenReturn(task);
        service.complete(handle, 2, 2, 0, new byte[]{3, 4});

        ArgumentCaptor<StoreGeneratedFileCommand> captor = ArgumentCaptor.forClass(StoreGeneratedFileCommand.class);
        verify(files, times(2)).storeGeneratedFile(captor.capture());
        assertThat(captor.getAllValues()).extracting(StoreGeneratedFileCommand::businessType)
                .containsExactly("ONBOARD_IMPORT_SOURCE", "ONBOARD_IMPORT_RESULT");
        assertThat(captor.getAllValues()).extracting(StoreGeneratedFileCommand::businessId)
                .containsOnly(21L);
    }
}
