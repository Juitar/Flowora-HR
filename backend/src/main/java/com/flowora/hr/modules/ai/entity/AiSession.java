package com.flowora.hr.modules.ai.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.time.LocalDateTime;
@Data @TableName("ai_session") public class AiSession { @TableId(type=IdType.ASSIGN_ID) private Long id; private Long userId; private String title; private String lastModule; private String lastPageRoute; private String status; private LocalDateTime lastMessageTime; @Version private Integer version; private Integer isDeleted; }
