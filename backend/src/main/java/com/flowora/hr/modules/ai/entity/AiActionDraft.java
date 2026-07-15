package com.flowora.hr.modules.ai.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.time.LocalDateTime;
@Data @TableName("ai_action_draft") public class AiActionDraft { @TableId(type=IdType.ASSIGN_ID) private Long id; private Long sessionId; private Long messageId; private Long userId; private String actionType; private String targetModule; private String businessPayload; private String riskLevel; private String status; private String prefillTokenHash; private LocalDateTime expireTime; @Version private Integer version; private Integer isDeleted; }
