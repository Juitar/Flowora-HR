package com.flowora.hr.modules.report.integration;

import java.util.List;

/** 异步导出执行时按任务创建人重新校验权限与员工数据范围的消费侧端口。 */
public interface ReportExportAuthorizationGateway {
    List<Long> resolveEmployeeScope(Long requesterId, String permissionCode,
                                    List<Long> requestedEmployeeIds, String requestId);

    List<Long> resolveDepartmentScope(Long requesterId, String permissionCode,
                                      List<Long> requestedDepartmentIds, String requestId);
}
