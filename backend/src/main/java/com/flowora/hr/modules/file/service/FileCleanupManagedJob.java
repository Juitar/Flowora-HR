package com.flowora.hr.modules.file.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.file.entity.FileAttachment;
import com.flowora.hr.modules.file.mapper.FileAttachmentMapper;
import com.flowora.hr.modules.system.service.ManagedJob;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FileCleanupManagedJob implements ManagedJob {
    private final FileAttachmentMapper attachments;
    private final MinioClient minio;
    private final RedissonClient redisson;
    @Override public String code() { return "file-cleanup"; }
    @Override @Scheduled(cron = "${file.cleanup-cron:0 30 3 * * *}")
    public void execute() {
        RLock lock = redisson.getLock("lock:job:file-cleanup");
        if (!lock.tryLock()) return;
        try {
            attachments.selectList(new LambdaQueryWrapper<FileAttachment>().eq(FileAttachment::getFileStatus, "DELETED").last("LIMIT 100"))
                    .forEach(this::purge);
        } finally {
            lock.unlock();
        }
    }
    private void purge(FileAttachment attachment) {
        try {
            minio.removeObject(RemoveObjectArgs.builder().bucket(attachment.getBucketName()).object(attachment.getObjectKey()).build());
            attachment.setFileStatus("PURGED"); attachments.updateById(attachment);
        } catch (Exception ignored) {
            // Keep DELETED so a later scheduled execution can safely retry cleanup.
        }
    }
}
