package com.flowora.hr.modules.organization.service;

import com.flowora.hr.modules.organization.dto.CreatePositionRequest;
import com.flowora.hr.modules.organization.dto.UpdatePositionRequest;
import com.flowora.hr.modules.organization.vo.PositionVO;

import java.util.List;

public interface PositionService {
    PositionVO create(CreatePositionRequest request);

    void update(Long id, UpdatePositionRequest request);

    void delete(Long id);

    PositionVO get(Long id);

    List<PositionVO> list(String sequence, Long departmentId, String keyword);
}
