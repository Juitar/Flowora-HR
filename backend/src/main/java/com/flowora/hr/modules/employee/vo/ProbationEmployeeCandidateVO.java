package com.flowora.hr.modules.employee.vo;

import java.time.LocalDate;

public record ProbationEmployeeCandidateVO(Long employeeId, String employeeNo, String name,
        Long departmentId, Long positionId, String jobLevel, LocalDate hireDate) {
}
