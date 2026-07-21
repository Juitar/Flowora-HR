package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("att_group_point")
public class AttendanceGroupPoint {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long groupId;
    private String pointName;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Integer radiusMeters;
    private String status;
    @TableLogic private Integer isDeleted;
}
