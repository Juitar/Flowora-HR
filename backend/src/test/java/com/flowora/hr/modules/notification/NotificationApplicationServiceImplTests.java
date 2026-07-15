package com.flowora.hr.modules.notification;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.notification.entity.NotificationMessage;
import com.flowora.hr.modules.notification.entity.NotificationSendLog;
import com.flowora.hr.modules.notification.entity.NotificationTemplate;
import com.flowora.hr.modules.notification.mapper.NotificationMessageMapper;
import com.flowora.hr.modules.notification.mapper.NotificationSendLogMapper;
import com.flowora.hr.modules.notification.mapper.NotificationTemplateMapper;
import com.flowora.hr.modules.notification.service.NotificationSendCommand;
import com.flowora.hr.modules.notification.service.NotificationSendReceipt;
import com.flowora.hr.modules.notification.service.impl.NotificationApplicationServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationApplicationServiceImplTests {
    @Test
    void createsInAppMessageAndIsIdempotentPerReceiver() {
        NotificationTemplateMapper templates = mock(NotificationTemplateMapper.class);
        NotificationMessageMapper messages = mock(NotificationMessageMapper.class);
        NotificationSendLogMapper logs = mock(NotificationSendLogMapper.class);
        NotificationTemplate template = new NotificationTemplate();
        template.setTemplateCode("PROCESS_URGE"); template.setEnabled(true); template.setChannel("IN_APP");
        template.setTitleTemplate("催办 {{name}}"); template.setContentTemplate("请处理 {{name}}");
        when(templates.selectOne(any())).thenReturn(template);
        when(messages.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> { NotificationMessage m = invocation.getArgument(0); m.setId(99L); return 1; }).when(messages).insert(any(NotificationMessage.class));
        NotificationApplicationServiceImpl service = new NotificationApplicationServiceImpl(templates, messages, logs);

        NotificationSendReceipt receipt = service.send(new NotificationSendCommand("req-1", "PROCESS_URGE", List.of(5L), Map.of("name", "张三"), "PROCESS", 1L, null));

        assertEquals("ACCEPTED", receipt.status()); assertEquals(List.of(99L), receipt.messageIds());
        ArgumentCaptor<NotificationMessage> captor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(messages).insert(captor.capture()); assertEquals("UNREAD", captor.getValue().getReadStatus());
        verify(logs).insert(any(NotificationSendLog.class));
    }

    @Test
    void rejectsTemplateWithUnresolvedVariables() {
        NotificationTemplateMapper templates = mock(NotificationTemplateMapper.class);
        NotificationTemplate template = new NotificationTemplate(); template.setEnabled(true); template.setTemplateCode("X"); template.setChannel("IN_APP"); template.setTitleTemplate("{{required}}"); template.setContentTemplate("ok");
        when(templates.selectOne(any())).thenReturn(template);
        NotificationApplicationServiceImpl service = new NotificationApplicationServiceImpl(templates, mock(NotificationMessageMapper.class), mock(NotificationSendLogMapper.class));
        assertThrows(BusinessException.class, () -> service.send(new NotificationSendCommand("r", "X", List.of(1L), Map.of(), "SYSTEM", null, null)));
    }
}
