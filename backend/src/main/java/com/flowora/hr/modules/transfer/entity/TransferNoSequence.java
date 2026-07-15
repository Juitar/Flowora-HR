package com.flowora.hr.modules.transfer.entity;
import com.baomidou.mybatisplus.annotation.*;import lombok.Data;import java.time.*;
@Data @TableName("transfer_no_sequence") public class TransferNoSequence {@TableId(type=IdType.ASSIGN_ID)private Long id;private String sequenceType;private LocalDate businessDate;private Integer currentSeq;@Version private Integer version;private LocalDateTime createTime;private LocalDateTime updateTime;}
