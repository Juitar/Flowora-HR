package com.flowora.hr.modules.notification.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data;
@Data @TableName("notification_template") public class NotificationTemplate {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private String templateCode; private String templateName; private String channel; private String titleTemplate; private String contentTemplate; private String variablesSchema; private Boolean enabled; private Integer isDeleted;
}
