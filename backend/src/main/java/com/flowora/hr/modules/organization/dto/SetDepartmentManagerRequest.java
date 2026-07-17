package com.flowora.hr.modules.organization.dto;

/** A null managerId explicitly clears the department manager. */
public record SetDepartmentManagerRequest(Long managerId) {
}
