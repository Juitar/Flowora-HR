package com.flowora.hr.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_login_log")
public class SysLoginLog {
    @TableId private Long id;
    private Long userId;
    @TableField("employee_no") private String employeeNo;
    private String loginIp; private String userAgent;
    private String loginResult; private String failReason; private LocalDateTime loginTime;
}
