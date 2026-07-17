package com.flowora.hr.modules.notification.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.notification.entity.NotificationMessage;
import com.flowora.hr.modules.notification.mapper.NotificationMessageMapper;
import com.flowora.hr.modules.notification.service.NotificationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationQueryServiceImpl implements NotificationQueryService {
    private final NotificationMessageMapper messages;

    @Override
    public long unreadCount(Long userId) {
        return messages.selectCount(new LambdaQueryWrapper<NotificationMessage>()
                .eq(NotificationMessage::getReceiverUserId, userId).eq(NotificationMessage::getReadStatus, "UNREAD")
                .eq(NotificationMessage::getIsDeleted, 0));
    }

    @Override
    public List<NotificationSummary> recent(Long userId, int limit) {
        return messages.selectList(new LambdaQueryWrapper<NotificationMessage>()
                .eq(NotificationMessage::getReceiverUserId, userId).eq(NotificationMessage::getIsDeleted, 0)
                .orderByDesc(NotificationMessage::getId).last("LIMIT " + Math.min(Math.max(limit, 1), 20))).stream()
                .map(value -> new NotificationSummary(value.getId(), value.getTitle(), value.getBusinessType(), value.getBusinessId(),
                        value.getLinkUrl(), value.getPriority(), null)).toList();
    }
}
