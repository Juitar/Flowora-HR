package com.flowora.hr.modules.employee.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.entity.EmployeeIoTask;
import com.flowora.hr.modules.employee.integration.EmployeeAccessContext;
import com.flowora.hr.modules.employee.integration.EmployeeAccessGateway;
import com.flowora.hr.modules.employee.mapper.EmployeeEventOutboxMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeIoTaskMapper;
import com.flowora.hr.modules.employee.service.impl.EmployeeIoServiceImpl;
import com.flowora.hr.modules.employee.service.impl.EmployeeIoWorker;
import com.flowora.hr.modules.employee.integration.EmployeeExternalGateway;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmployeeIoServiceImplTest {
    @Test
    void rejectsTaskLookupByAnotherOperator() {
        EmployeeIoTaskMapper taskMapper = mock(EmployeeIoTaskMapper.class);
        EmployeeIoTask task = new EmployeeIoTask();
        task.setTaskId("export-1");
        task.setTaskType("EXPORT");
        task.setOperatorId(99L);
        when(taskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(task);
        EmployeeAccessGateway access = mock(EmployeeAccessGateway.class);
        when(access.resolve("emp:detail:export", null)).thenReturn(
                new EmployeeAccessContext(true, false, null, java.util.Set.of(), java.util.Set.of(), java.util.Set.of(), false, false, 7L));

        EmployeeIoServiceImpl service = new EmployeeIoServiceImpl(taskMapper, mock(EmployeeEventOutboxMapper.class),
                access, mock(EmployeeExternalGateway.class), new ObjectMapper(), mock(EmployeeIoWorker.class));

        assertThrows(BusinessException.class, () -> service.task("export-1", "EXPORT"));
    }
}
