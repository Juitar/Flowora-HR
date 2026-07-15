package com.flowora.hr.modules.transfer.entity;
import com.baomidou.mybatisplus.annotation.*;import lombok.Data;import java.math.BigDecimal;import java.time.*;
@Data @TableName("transfer_onboarding") public class TransferOnboarding {
 @TableId(type=IdType.ASSIGN_ID)private Long id;private Long processId;private String name;private Integer gender;private String phone;private String email;private String idCard;
 private LocalDate expectedHireDate;private Long departmentId;private Long positionId;private String jobLevel;private Integer hireType;private Integer probationMonths;
 private BigDecimal probationRatio;private Long directReportId;private Integer contractType;private LocalDate contractExpireDate;private Long salaryAccountId;
 private BigDecimal baseSalary;private BigDecimal positionAllowance;private BigDecimal performanceBase;private BigDecimal socialSecurityBase;private BigDecimal socialSecurityRate;
 private BigDecimal housingFundBase;private BigDecimal housingFundRate;private String bankAccount;private String bankName;private String workLocation;private LocalDateTime createTime;private LocalDateTime updateTime;
}
