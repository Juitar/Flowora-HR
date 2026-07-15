package com.flowora.hr.modules.ai.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data;
@Data @TableName("ai_feedback") public class AiFeedback { @TableId(type=IdType.ASSIGN_ID) private Long id; private Long messageId; private Long userId; private String feedbackType; private String reasonCode; private String commentSummary; private Integer isDeleted; }
