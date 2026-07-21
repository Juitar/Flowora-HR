package com.flowora.hr.modules.salary.service.impl;

import com.flowora.hr.modules.salary.service.SalaryBatchCalculationLock;
import com.flowora.hr.modules.salary.service.SalaryTechnicalException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Component
public class RedisSalaryBatchCalculationLock implements SalaryBatchCalculationLock {
    private static final Duration LOCK_TTL = Duration.ofMinutes(30);
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    public RedisSalaryBatchCalculationLock(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String acquire(Long batchId) {
        if (batchId == null) throw new SalaryTechnicalException("薪资批次锁参数不完整");
        String token = UUID.randomUUID().toString();
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key(batchId), token, LOCK_TTL);
            if (!Boolean.TRUE.equals(acquired)) {
                throw new SalaryTechnicalException("薪资批次正在计算，请稍后重试");
            }
            return token;
        } catch (SalaryTechnicalException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new SalaryTechnicalException("薪资批次分布式锁不可用", exception);
        }
    }

    @Override
    public void release(Long batchId, String token) {
        if (batchId == null || token == null) return;
        try {
            redisTemplate.execute(UNLOCK_SCRIPT, List.of(key(batchId)), token);
        } catch (RuntimeException exception) {
            throw new SalaryTechnicalException("薪资批次分布式锁释放失败", exception);
        }
    }

    private String key(Long batchId) {
        return "lock:salary:batch:" + batchId;
    }
}
