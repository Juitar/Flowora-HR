package com.flowora.hr.modules.system.service.impl;

import com.flowora.hr.modules.system.entity.SysJob;
import com.flowora.hr.modules.system.entity.SysJobLog;
import com.flowora.hr.modules.system.mapper.SysJobLogMapper;
import com.flowora.hr.modules.system.service.ManagedJob;
import com.flowora.hr.modules.system.service.SystemJobService;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RedissonClient;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class SystemJobServiceImpl implements SystemJobService {
    private final RedissonClient redisson; private final SysJobLogMapper logMapper; private final java.util.List<ManagedJob> jobs;
    @Override public void trigger(SysJob job, String triggerType) {
        Map<String, ManagedJob> registry = jobs.stream().collect(Collectors.toMap(ManagedJob::code, j -> j));
        ManagedJob handler = registry.get(job.getJobCode());
        if (handler == null) throw new IllegalArgumentException("未注册任务: " + job.getJobCode());
        RLock lock = redisson.getLock("lock:job:" + job.getJobCode());
        if (!lock.tryLock()) return;
        SysJobLog log = new SysJobLog(); log.setJobId(job.getId()); log.setJobCode(job.getJobCode()); log.setStartTime(LocalDateTime.now()); log.setExecuteStatus("RUNNING"); log.setTriggerType(triggerType); logMapper.insert(log);
        long started = System.currentTimeMillis();
        try { handler.execute(); log.setExecuteStatus("SUCCESS"); }
        catch (Exception exception) { log.setExecuteStatus("FAILED"); log.setErrorMessage(exception.getMessage()); }
        finally { log.setEndTime(LocalDateTime.now()); log.setDurationMs((int) (System.currentTimeMillis() - started)); logMapper.updateById(log); lock.unlock(); }
    }
}
