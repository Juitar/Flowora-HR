package com.flowora.hr.modules.transfer.integration;
import com.flowora.hr.common.exception.BusinessException;import com.flowora.hr.modules.transfer.constant.TransferErrorCode;import com.flowora.hr.modules.transfer.vo.ApprovalTimelineItem;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;import org.springframework.context.annotation.*;import org.springframework.context.annotation.Profile;import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;import java.util.*;import java.util.concurrent.ConcurrentHashMap;import java.util.concurrent.atomic.AtomicLong;
/** Test-only doubles. Production must supply real module adapters. */
@Configuration @Profile("test")
public class TransferMockIntegrationConfig {
 @Bean @ConditionalOnMissingBean TransferActorProvider transferActorProvider(){return new TransferActorProvider(){private Long id(){var a=SecurityContextHolder.getContext().getAuthentication();if(a==null||!a.isAuthenticated())throw new BusinessException(TransferErrorCode.CALLER_INVALID,"未获取到当前用户");try{return Long.valueOf(a.getName());}catch(Exception e){throw new BusinessException(TransferErrorCode.CALLER_INVALID,"开发期认证主体必须为数字ID");}}public Long userId(){return id();}public Long employeeId(){return id();}};}
 @Bean @ConditionalOnMissingBean ApprovalGateway approvalGateway(){return new ApprovalGateway(){private final AtomicLong ids=new AtomicLong(88000);private final Map<Long,ApprovalRuntime> states=new ConcurrentHashMap<>();public ApprovalStartResult start(ApprovalStartCommand c){long id=ids.incrementAndGet();states.put(id,new ApprovalRuntime("测试审批节点","测试审批人",false));return new ApprovalStartResult(id,"RUNNING","测试审批节点",0);}public void cancel(Long id,String requestId){states.remove(id);}public void urge(Long id,String requestId){}public List<ApprovalTimelineItem> timeline(Long id){return List.of(new ApprovalTimelineItem("测试审批节点","测试审批人","PENDING",null,LocalDateTime.now()));}public ApprovalRuntime runtime(Long id){return states.getOrDefault(id,new ApprovalRuntime(null,null,false));}};}
 @Bean @ConditionalOnMissingBean AccountLifecycleGateway accountLifecycleGateway(){return new AccountLifecycleGateway(){public AccountResult create(AccountCreateCommand c){return new AccountResult(900000L+c.employeeId(),"PASSWORD_EXPIRED",1,true,false,null);}public AccountResult disable(AccountDisableCommand c){return new AccountResult(900000L+c.employeeId(),"DISABLED",2,true,false,null);}};}
 @Bean @ConditionalOnMissingBean TransferNotificationGateway notificationGateway(){return (a,b,c,d,e)->{};}
 @Bean @ConditionalOnMissingBean TransferAttachmentGateway attachmentGateway(){return new TransferAttachmentGateway(){public void bind(Collection<Long>a,String b,Long c,String d){}public Long storeExport(String a,byte[]b,Long c,Long d,String e){return Math.abs((long)Objects.hash(a,e));}};}
 @Bean @ConditionalOnMissingBean AttendanceLifecycleGateway attendanceGateway(){return (a,b,c)->{};}
 @Bean @ConditionalOnMissingBean TransferAuditGateway auditGateway(){return (a,b,c,d,e)->{};}
 @Bean @ConditionalOnMissingBean TransferDataScopeGateway dataScopeGateway(){return (permission,employee,departments)->true;}
 @Bean @ConditionalOnMissingBean TransferEventPublisher eventPublisher(){return (a,b)->{};}
}
