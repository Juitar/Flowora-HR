package com.flowora.hr.modules.transfer.entity;
import com.baomidou.mybatisplus.annotation.*;import lombok.Data;import java.time.*;
@Data @TableName("transfer_export_task") public class TransferExportTask {@TableId(type=IdType.ASSIGN_ID)private Long id;private String taskId;private String status;private Long operatorId;private String requestId;private String queryJson;private Integer totalCount;private Long attachmentId;private String fileName;private String errorCode;private String errorMessage;private LocalDateTime createTime;private LocalDateTime updateTime;}
