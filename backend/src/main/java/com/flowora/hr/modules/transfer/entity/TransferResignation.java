package com.flowora.hr.modules.transfer.entity;
import com.baomidou.mybatisplus.annotation.*;import lombok.Data;import java.time.*;
@Data @TableName("transfer_resignation") public class TransferResignation {@TableId(type=IdType.ASSIGN_ID)private Long id;private Long processId;private Long employeeId;private LocalDate resignDate;private String resignReason;private String resignType;private String detailReason;private Long handoverPersonId;private String handoverNote;private Long effectiveDepartmentId;private LocalDateTime createTime;private LocalDateTime updateTime;}
