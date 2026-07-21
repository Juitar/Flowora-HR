package com.flowora.hr.modules.transfer.entity;
import com.baomidou.mybatisplus.annotation.*;import lombok.Data;import java.time.*;
@Data @TableName("transfer_process") public class TransferProcess {
 @TableId(type=IdType.ASSIGN_ID) private Long id;private String processNo;private Long employeeId;private String transferType;private Integer status;
 private String effectStatus;private String effectErrorCode;private String effectErrorMessage;private String organizationVersion;private String applyReason;
 private Long applicantId;private Long processInstanceId;private LocalDate effectiveDate;private LocalDateTime actualEffectiveDate;private String rejectReason;
 private String closeReason;private LocalDateTime closedTime;@Version private Integer version;@TableLogic private Integer isDeleted;
 private LocalDateTime createTime;private LocalDateTime updateTime;private Long creatorId;private Long updaterId;
}
