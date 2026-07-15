package com.flowora.hr.modules.report.integration;

/**
 * 员工档案 EmployeeBankPaymentQueryService 的报表消费侧适配端口。
 *
 * <p>实现方必须在单体内调用员工档案导出的 Application Service，不得通过内部 HTTP
 * 或直接访问员工档案表。完整银行卡号仅能用于银行代发文件生成。</p>
 */
public interface ReportEmployeeBankPaymentGateway {
    ReportEmployeeBankPaymentResult query(ReportEmployeeBankPaymentQuery query);
}
