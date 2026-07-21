package com.flowora.hr.modules.transfer.entity;
import com.baomidou.mybatisplus.annotation.*;import lombok.Data;import java.time.*;
@Data @TableName("transfer_operation_record") public class TransferOperationRecord {@TableId(type=IdType.ASSIGN_ID)private Long id;private String requestId;private String operationType;private Long aggregateId;private String status;private String resultJson;private String errorCode;private LocalDateTime createTime;private LocalDateTime updateTime;}
