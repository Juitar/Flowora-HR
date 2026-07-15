package com.flowora.hr.modules.employee.event;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; import com.flowora.hr.modules.employee.entity.EmployeeEventOutbox;
import com.flowora.hr.modules.employee.integration.EmployeeExternalGateway; import com.flowora.hr.modules.employee.mapper.EmployeeEventOutboxMapper;
import lombok.RequiredArgsConstructor; import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty; import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component; import java.time.LocalDateTime;
@Component @RequiredArgsConstructor @ConditionalOnProperty(prefix="employee.outbox",name="publisher-enabled",havingValue="true")
public class EmployeeOutboxDispatcher {
 private final EmployeeEventOutboxMapper mapper; private final EmployeeExternalGateway gateway;
 @Scheduled(fixedDelayString="${employee.outbox.fixed-delay-ms:5000}") public void dispatch(){for(EmployeeEventOutbox event:mapper.selectList(new LambdaQueryWrapper<EmployeeEventOutbox>().in(EmployeeEventOutbox::getStatus,"PENDING","FAILED").and(q->q.isNull(EmployeeEventOutbox::getNextRetryTime).or().le(EmployeeEventOutbox::getNextRetryTime,LocalDateTime.now())).orderByAsc(EmployeeEventOutbox::getCreateTime).last("LIMIT 100"))){try{gateway.publishEvent(event.getEventId(),event.getEventType(),event.getPayload());event.setStatus("PUBLISHED");event.setPublishedTime(LocalDateTime.now());}catch(RuntimeException ex){event.setStatus("FAILED");event.setRetryCount((event.getRetryCount()==null?0:event.getRetryCount())+1);event.setNextRetryTime(LocalDateTime.now().plusSeconds(Math.min(300,1L<<Math.min(8,event.getRetryCount()))));}mapper.updateById(event);}}
}
