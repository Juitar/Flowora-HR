package com.flowora.hr.modules.notification.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.time.LocalDateTime;
@Data @TableName("notification_message") public class NotificationMessage {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private String requestId; private Long receiverUserId; private Long senderUserId; private String businessType; private Long businessId; private String templateCode; private String title; private String content; private String linkUrl; private String priority; private String readStatus; private LocalDateTime readTime; private Integer isDeleted;
}
