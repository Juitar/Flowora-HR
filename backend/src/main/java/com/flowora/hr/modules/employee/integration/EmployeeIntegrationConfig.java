package com.flowora.hr.modules.employee.integration;
import com.flowora.hr.common.exception.BusinessException; import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean; import org.springframework.context.annotation.*;
@Configuration public class EmployeeIntegrationConfig {
 @Bean @ConditionalOnMissingBean(EmployeeAccessGateway.class) EmployeeAccessGateway unavailableAccess() {
  return (permission,target) -> { throw unavailable(); };
 }
 @Bean @ConditionalOnMissingBean(EmployeeExternalGateway.class) EmployeeExternalGateway unavailableExternal() {
  return new EmployeeExternalGateway() {
   public void updateAccountPhone(Long a,String b,String c){throw unavailable();}
   public Long storeImportSource(String a,byte[] b,Long c,Long d,String e){throw unavailable();}
   public Long storeResult(String a,byte[] b,Long c,Long d,String e,String f){throw unavailable();}
   public void audit(String a,Long b,String c){throw unavailable();}
   public void publishEvent(String a,String b,String c){throw unavailable();}
  };
 }
 private static BusinessException unavailable(){return new BusinessException(EmployeeErrorCode.INTEGRATION_UNAVAILABLE,"员工档案依赖的外部能力尚未接入");}
}
