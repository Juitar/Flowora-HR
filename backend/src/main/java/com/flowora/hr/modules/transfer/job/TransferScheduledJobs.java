package com.flowora.hr.modules.transfer.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.transfer.entity.TransferProcess;
import com.flowora.hr.modules.transfer.enums.TransferStatus;
import com.flowora.hr.modules.transfer.enums.TransferType;
import com.flowora.hr.modules.transfer.integration.ApprovalGateway;
import com.flowora.hr.modules.transfer.mapper.TransferProcessMapper;
import com.flowora.hr.modules.transfer.service.TransferEffectService;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix="transfer.jobs", name="enabled", havingValue="true", matchIfMissing=true)
public class TransferScheduledJobs {
    private final RedissonClient redisson;
    private final TransferEffectService effects;
    private final TransferProcessMapper processMapper;
    private final ApprovalGateway approval;

    @Scheduled(cron="${transfer.jobs.daily-cron:0 10 0 * * *}")
    public void daily(){
        var lock=redisson.getLock("lock:resignation:job");
        if(!lock.tryLock())return;
        try{effects.applyDueResignations();effects.sendRegularizationReminders();expireOnboarding();}
        finally{if(lock.isHeldByCurrentThread())lock.unlock();}
    }

    @Scheduled(fixedDelayString="${transfer.jobs.retry-delay-ms:60000}")
    public void retry(){
        var lock=redisson.getLock("lock:transfer:effect-retry");
        if(!lock.tryLock())return;
        try{effects.retryFailed();reconcileCancelledApprovals();}finally{if(lock.isHeldByCurrentThread())lock.unlock();}
    }

    private void reconcileCancelledApprovals(){
        for(TransferProcess p:processMapper.selectList(new LambdaQueryWrapper<TransferProcess>()
                .eq(TransferProcess::getStatus,TransferStatus.PENDING_APPROVAL.code())
                .isNotNull(TransferProcess::getProcessInstanceId))){
            try{
                if(!"CANCELLED".equalsIgnoreCase(approval.status(p.getProcessInstanceId(),p.getApplicantId())))continue;
                p.setStatus(TransferStatus.WITHDRAWN.code());
                p.setCloseReason("审批中心已撤回，自动同步人事流程状态");
                p.setClosedTime(LocalDateTime.now());
                processMapper.updateById(p);
            }catch(RuntimeException ignored){ }
        }
    }

    private void expireOnboarding(){
        LocalDateTime cutoff=LocalDateTime.now().minusDays(30);
        for(TransferProcess p:processMapper.selectList(new LambdaQueryWrapper<TransferProcess>()
                .eq(TransferProcess::getTransferType,TransferType.ONBOARDING.name())
                .eq(TransferProcess::getStatus,TransferStatus.APPROVED.code())
                .lt(TransferProcess::getUpdateTime,cutoff))){
            p.setStatus(TransferStatus.EXPIRED.code());
            p.setCloseReason("审批通过后超过30天未确认到岗");
            p.setClosedTime(LocalDateTime.now());
            processMapper.updateById(p);
        }
    }

}
