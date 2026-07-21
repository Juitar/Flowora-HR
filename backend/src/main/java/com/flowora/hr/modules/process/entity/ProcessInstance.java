package com.flowora.hr.modules.process.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("process_instance")
public class ProcessInstance {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String processType;
    private String businessModule;
    private Long businessId;
    private String businessCode;
    private String businessKey;
    private String title;
    private String businessSummary;
    private String callbackKey;
    private Integer submitRound;
    private String routeNodeKeys;
    private Long applicantUserId;
    private Long applicantEmployeeId;
    private String status;
    private Integer version;
    private LocalDateTime submittedAt;
    private LocalDateTime completedAt;
    private Boolean isDeleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
