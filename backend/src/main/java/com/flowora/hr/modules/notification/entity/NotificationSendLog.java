package com.flowora.hr.modules.notification.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.time.LocalDateTime;
@Data @TableName("notification_send_log") public class NotificationSendLog {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Long messageId; private Long receiverUserId; private String channel; private String targetAddress; private String sendStatus; private Integer retryCount; private LocalDateTime nextRetryTime; private String errorMessage; private LocalDateTime sentTime; private Integer isDeleted;
}
