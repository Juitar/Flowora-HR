package com.flowora.hr.modules.transfer.job;

import com.flowora.hr.modules.transfer.mapper.TransferProcessMapper;
import com.flowora.hr.modules.transfer.integration.ApprovalGateway;
import com.flowora.hr.modules.transfer.service.TransferEffectService;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransferScheduledJobsTests {
    @Test
    void dailyOwnsOnlyTransferEffectsAndOnboardingExpiration() {
        RedissonClient redisson = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        TransferEffectService effects = mock(TransferEffectService.class);
        TransferProcessMapper processes = mock(TransferProcessMapper.class);
        when(redisson.getLock("lock:resignation:job")).thenReturn(lock);
        when(lock.tryLock()).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        when(processes.selectList(any())).thenReturn(List.of());

        new TransferScheduledJobs(redisson, effects, processes, mock(ApprovalGateway.class)).daily();

        verify(effects).applyDueResignations();
        verify(effects).sendRegularizationReminders();
        verify(processes, times(1)).selectList(any());
        verify(lock).unlock();
    }
}
