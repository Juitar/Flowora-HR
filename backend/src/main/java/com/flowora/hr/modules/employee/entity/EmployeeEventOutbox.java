package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.time.LocalDateTime;
@Data @TableName("employee_event_outbox") public class EmployeeEventOutbox {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private String eventId; private String eventType; private String aggregateId;
 private String payload; private String status; private Integer retryCount; private LocalDateTime nextRetryTime; private LocalDateTime publishedTime;
 private LocalDateTime createTime; private LocalDateTime updateTime;
}
