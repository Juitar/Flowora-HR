package com.flowora.hr.modules.organization.service;

import com.flowora.hr.modules.organization.dto.ValidateOrganizationRequest;
import com.flowora.hr.modules.organization.enums.OrganizationLoadMode;
import com.flowora.hr.modules.organization.vo.DepartmentDescendantsVO;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import com.flowora.hr.modules.organization.vo.OrganizationChildrenVO;
import com.flowora.hr.modules.organization.vo.OrganizationSearchResultVO;
import com.flowora.hr.modules.organization.vo.OrganizationTreeVO;
import com.flowora.hr.modules.organization.vo.OrganizationValidationVO;
import com.flowora.hr.modules.organization.vo.AttendanceDepartmentCandidateVO;
import com.flowora.hr.common.result.PageResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface OrganizationQueryService {
    OrganizationTreeVO tree(Long rootNodeId, int depth, boolean includeEmployees,
                            Set<String> employeeStatuses, LocalDateTime effectiveTime,
                            OrganizationLoadMode loadMode);

    OrganizationChildrenVO children(Long departmentNodeId, String cursor, int size, LocalDateTime effectiveTime);

    List<OrganizationSearchResultVO> search(String keyword, int size);

    List<DepartmentVO> departmentTree(LocalDateTime effectiveTime);

    /**
     * Provides department labels to internal, already-authorized business projections.
     * This does not resolve the caller's data scope; callers must pass only a frozen,
     * revalidated department set.
     */
    Map<Long, String> departmentNameProjection(Set<Long> departmentIds);

    PageResult<AttendanceDepartmentCandidateVO> attendanceDepartmentCandidates(
            String keyword, List<Long> departmentIds, long page, long pageSize);

    OrganizationValidationVO validate(ValidateOrganizationRequest request);

    DepartmentDescendantsVO descendants(Long departmentId, boolean includeSelf, LocalDateTime effectiveTime);
}
