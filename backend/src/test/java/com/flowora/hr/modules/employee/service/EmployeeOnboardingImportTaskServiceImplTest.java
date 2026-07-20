package com.flowora.hr.modules.employee.service;

import com.flowora.hr.modules.employee.entity.EmployeeIoTask;
import com.flowora.hr.modules.employee.mapper.EmployeeIoTaskMapper;
import com.flowora.hr.modules.employee.service.impl.EmployeeOnboardingImportTaskServiceImpl;
import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;
import com.flowora.hr.modules.file.service.FileIntegrationApplicationService;
import com.flowora.hr.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
        service.complete(handle, 2, 2, 0, new byte[]{3, 4}, null);

        ArgumentCaptor<StoreGeneratedFileCommand> captor = ArgumentCaptor.forClass(StoreGeneratedFileCommand.class);
        verify(files, times(2)).storeGeneratedFile(captor.capture());
        assertThat(captor.getAllValues()).extracting(StoreGeneratedFileCommand::businessType)
                .containsExactly("ONBOARD_IMPORT_SOURCE", "ONBOARD_IMPORT_RESULT");
        assertThat(captor.getAllValues()).extracting(StoreGeneratedFileCommand::businessId)
                .containsOnly(21L);
    }

    @Test
    void marksTaskFailedWhenEveryImportedRowFails() {
        EmployeeIoTaskMapper tasks = mock(EmployeeIoTaskMapper.class);
        FileIntegrationApplicationService files = mock(FileIntegrationApplicationService.class);
        when(files.storeGeneratedFile(any())).thenReturn(72L);
        EmployeeOnboardingImportTaskServiceImpl service = new EmployeeOnboardingImportTaskServiceImpl(tasks, files);
        var handle = new com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService.Handle(21L, "onboard_test", "request", 9L);
        EmployeeIoTask task = new EmployeeIoTask(); task.setId(handle.id());
        when(tasks.selectById(handle.id())).thenReturn(task);

        service.complete(handle, 2, 0, 2, new byte[]{3, 4}, "第2行：目标部门或职位不存在\n第3行：手机号已存在");

        assertThat(task.getStatus()).isEqualTo("FAILED");
        assertThat(task.getErrorSummary()).contains("第2行：目标部门或职位不存在", "第3行：手机号已存在");
    }

    @Test
    void allowsOwnerAndAdministratorButRejectsOtherUsers() {
        EmployeeIoTaskMapper tasks = mock(EmployeeIoTaskMapper.class);
        FileIntegrationApplicationService files = mock(FileIntegrationApplicationService.class);
        EmployeeOnboardingImportTaskServiceImpl service = new EmployeeOnboardingImportTaskServiceImpl(tasks, files);
        EmployeeIoTask task = new EmployeeIoTask(); task.setTaskId("onboard_test"); task.setTaskType("ONBOARD_IMPORT"); task.setOperatorId(9L);
        when(tasks.selectOne(any())).thenReturn(task);

        assertThat(service.task("onboard_test", 9L, false).taskId()).isEqualTo("onboard_test");
        assertThatThrownBy(() -> service.task("onboard_test", 10L, false)).isInstanceOf(BusinessException.class);
        assertThat(service.task("onboard_test", 10L, true).taskId()).isEqualTo("onboard_test");
    }
}
