package com.flowora.hr.modules.notification.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException; import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.modules.notification.entity.*; import com.flowora.hr.modules.notification.mapper.*; import com.flowora.hr.modules.notification.service.*;
import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime; import java.util.*;

@Service @RequiredArgsConstructor
public class NotificationApplicationServiceImpl implements NotificationApplicationService {
 private final NotificationTemplateMapper templates; private final NotificationMessageMapper messages; private final NotificationSendLogMapper logs;
 @Override @Transactional public NotificationSendReceipt send(NotificationSendCommand command) {
  NotificationTemplate template=templates.selectOne(new LambdaQueryWrapper<NotificationTemplate>().eq(NotificationTemplate::getTemplateCode,command.templateCode()).eq(NotificationTemplate::getEnabled,true).eq(NotificationTemplate::getIsDeleted,0));
  if(template==null) throw new BusinessException(ErrorCodes.INVALID_REQUEST,"通知模板不存在或已停用");
  List<Long> ids=new ArrayList<>();
  for(Long receiver:command.receiverUserIds()) {
   NotificationMessage existing=messages.selectOne(new LambdaQueryWrapper<NotificationMessage>().eq(NotificationMessage::getRequestId,command.requestId()).eq(NotificationMessage::getReceiverUserId,receiver).eq(NotificationMessage::getTemplateCode,command.templateCode()));
   if(existing!=null){ids.add(existing.getId());continue;}
   NotificationMessage message=new NotificationMessage(); message.setRequestId(command.requestId()); message.setReceiverUserId(receiver); message.setBusinessType(command.businessType()); message.setBusinessId(command.businessId()); message.setTemplateCode(command.templateCode()); message.setPriority(Optional.ofNullable(command.priority()).orElse("NORMAL")); message.setReadStatus("UNREAD"); message.setTitle(render(template.getTitleTemplate(),command.variables())); message.setContent(render(template.getContentTemplate(),command.variables())); messages.insert(message); ids.add(message.getId());
   NotificationSendLog inApp=new NotificationSendLog(); inApp.setMessageId(message.getId()); inApp.setReceiverUserId(receiver); inApp.setChannel("IN_APP"); inApp.setSendStatus("SENT"); inApp.setSentTime(LocalDateTime.now()); logs.insert(inApp);
   if("EMAIL".equals(template.getChannel())||"ALL".equals(template.getChannel())) { NotificationSendLog email=new NotificationSendLog(); email.setMessageId(message.getId()); email.setReceiverUserId(receiver); email.setChannel("EMAIL"); email.setSendStatus("PENDING"); email.setRetryCount(0); email.setNextRetryTime(LocalDateTime.now()); logs.insert(email); }
  }
  return new NotificationSendReceipt(command.requestId(),ids,"ACCEPTED");
 }
 private String render(String source, Map<String,String> variables){ String value=source; for(Map.Entry<String,String> entry:Optional.ofNullable(variables).orElse(Map.of()).entrySet()) value=value.replace("{{"+entry.getKey()+"}}",entry.getValue()); if(value.matches(".*\\{\\{[^}]+}}.*")) throw new BusinessException(ErrorCodes.INVALID_REQUEST,"通知模板变量缺失"); return value; }
}
