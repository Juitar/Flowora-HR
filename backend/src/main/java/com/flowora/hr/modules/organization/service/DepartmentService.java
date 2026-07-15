package com.flowora.hr.modules.organization.service;

import com.flowora.hr.modules.organization.dto.CreateDepartmentRequest;
import com.flowora.hr.modules.organization.dto.MoveDepartmentRequest;
import com.flowora.hr.modules.organization.dto.UpdateDepartmentRequest;
import com.flowora.hr.modules.organization.vo.DepartmentVO;

public interface DepartmentService {
    DepartmentVO create(CreateDepartmentRequest request);

    void update(Long id, UpdateDepartmentRequest request);

    void move(Long id, MoveDepartmentRequest request);

    void delete(Long id);

    DepartmentVO get(Long id);

}
