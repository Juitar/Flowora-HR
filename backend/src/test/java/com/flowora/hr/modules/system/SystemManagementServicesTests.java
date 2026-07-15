package com.flowora.hr.modules.system;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.system.entity.SysConfig;
import com.flowora.hr.modules.system.entity.SysJob;
import com.flowora.hr.modules.system.entity.SysJobLog;
import com.flowora.hr.modules.system.entity.SystemAuditLog;
import com.flowora.hr.modules.system.mapper.SysConfigMapper;
import com.flowora.hr.modules.system.mapper.SysJobLogMapper;
import com.flowora.hr.modules.system.mapper.SystemAuditLogMapper;
import com.flowora.hr.modules.system.service.AuditEvent;
import com.flowora.hr.modules.system.service.ManagedJob;
import com.flowora.hr.modules.system.service.impl.AuditServiceImpl;
import com.flowora.hr.modules.system.service.impl.SystemConfigServiceImpl;
import com.flowora.hr.modules.system.service.impl.SystemJobServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SystemManagementServicesTests {
    @Test
    void masksSensitiveAuditFieldsBeforePersistingThem() {
        SystemAuditLogMapper mapper = mock(SystemAuditLogMapper.class);
        AuditServiceImpl service = new AuditServiceImpl(mapper);

        service.record(new AuditEvent(10L, "profile", "UPDATE", "EMPLOYEE", 100L, "r1",
                "password=secret, token: abc", "bankCard=6222", "SUCCESS", null));

        ArgumentCaptor<SystemAuditLog> captor = ArgumentCaptor.forClass(SystemAuditLog.class);
        verify(mapper).insert(captor.capture());
        assertEquals("password=***, token=***", captor.getValue().getOldValue());
        assertEquals("bankCard=***", captor.getValue().getNewValue());
    }

    @Test
    void rejectsUpdatesToNonEditableSystemConfiguration() {
        SysConfigMapper mapper = mock(SysConfigMapper.class);
        SysConfig config = new SysConfig(); config.setId(1L); config.setEditable(false); config.setIsDeleted(0);
        when(mapper.selectById(1L)).thenReturn(config);
        SystemConfigServiceImpl service = new SystemConfigServiceImpl(mapper);

        assertThrows(BusinessException.class, () -> service.update(1L, "new-value"));
        verify(mapper, never()).updateById(any(SysConfig.class));
    }

    @Test
    void skipsJobExecutionWhenDistributedLockIsUnavailable() {
        RedissonClient redisson = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        SysJobLogMapper logs = mock(SysJobLogMapper.class);
        ManagedJob handler = mock(ManagedJob.class);
        SysJob job = new SysJob(); job.setId(1L); job.setJobCode("cleanup");
        when(handler.code()).thenReturn("cleanup");
        when(redisson.getLock("lock:job:cleanup")).thenReturn(lock);
        when(lock.tryLock()).thenReturn(false);
        SystemJobServiceImpl service = new SystemJobServiceImpl(redisson, logs, List.of(handler));

        service.trigger(job, "MANUAL");

        verify(handler, never()).execute();
        verifyNoInteractions(logs);
    }

    @Test
    void recordsFailedJobExecutionAndReleasesLock() {
        RedissonClient redisson = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        SysJobLogMapper logs = mock(SysJobLogMapper.class);
        ManagedJob handler = mock(ManagedJob.class);
        SysJob job = new SysJob(); job.setId(1L); job.setJobCode("cleanup");
        when(handler.code()).thenReturn("cleanup");
        doThrow(new IllegalStateException("storage unavailable")).when(handler).execute();
        when(redisson.getLock("lock:job:cleanup")).thenReturn(lock);
        when(lock.tryLock()).thenReturn(true);
        SystemJobServiceImpl service = new SystemJobServiceImpl(redisson, logs, List.of(handler));

        service.trigger(job, "MANUAL");

        ArgumentCaptor<SysJobLog> captor = ArgumentCaptor.forClass(SysJobLog.class);
        verify(logs).updateById(captor.capture());
        assertEquals("FAILED", captor.getValue().getExecuteStatus());
        assertEquals("storage unavailable", captor.getValue().getErrorMessage());
        verify(lock).unlock();
    }
}
