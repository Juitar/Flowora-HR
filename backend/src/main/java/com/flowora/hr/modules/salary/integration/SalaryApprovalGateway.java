package com.flowora.hr.modules.salary.integration;

/**
 * 对审批中心 ProcessApplicationService.start(...) 的薪资消费侧适配端口。
 * 审批模块合入后由适配器完成类型转换，薪资模块不通过 HTTP 自调用。
 */
public interface SalaryApprovalGateway {
    SalaryApprovalStartResult start(SalaryApprovalStartRequest request);
}
