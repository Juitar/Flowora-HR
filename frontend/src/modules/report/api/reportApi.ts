import axios from 'axios'
import { ApiBusinessError, httpClient } from '../../../shared/http/client'
import type { Result } from '../../../shared/types/api'
import type { DecisionDashboardData, DepartmentRow, ExportTask, HrDashboardData, Identifier, PageResult, QualityIssue, QualityResponse, ReportTableData } from '../types/report'

export class ReportApiError extends Error { constructor(message: string, public readonly kind: 'forbidden' | 'unavailable' | 'conflict' | 'business') { super(message) } }
async function unwrap<T>(request: Promise<{ data: Result<T> }>): Promise<T> {
  try { return (await request).data.data }
  catch (error) {
    if (axios.isCancel(error)) throw error
    if (error instanceof ApiBusinessError) {
      if (error.message.includes('无权')) throw new ReportApiError(error.message, 'forbidden')
      if (error.code === 201001 || error.message.includes('尚未装配')) throw new ReportApiError(error.message, 'unavailable')
      if (error.message.includes('冲突')) throw new ReportApiError(error.message, 'conflict')
      throw new ReportApiError(error.message, 'business')
    }
    if (axios.isAxiosError(error)) {
      const status = error.response?.status
      const message = (error.response?.data as Partial<Result<unknown>> | undefined)?.message ?? (status ? `请求失败（${status}）` : '无法连接后端服务')
      if (status === 401 || status === 403) throw new ReportApiError(message, 'forbidden')
      if (status === 409) throw new ReportApiError(message, 'conflict')
      if (!error.response || [502,503,504].includes(status ?? 0)) throw new ReportApiError(message, 'unavailable')
      throw new ReportApiError(message, 'business')
    }
    throw new ReportApiError(error instanceof Error ? error.message : '请求失败', 'business')
  }
}

export const reportApi = {
  hr(month: string, signal?: AbortSignal) { return unwrap(httpClient.get<Result<QualityResponse<HrDashboardData>>>('/reports/dashboard/hr', { params: { month }, signal })) },
  department(month: string, signal?: AbortSignal) { return unwrap(httpClient.get<Result<QualityResponse<DepartmentRow[]>>>('/reports/dashboard/department', { params: { month }, signal })) },
  decision(month: string, signal?: AbortSignal) { return unwrap(httpClient.get<Result<QualityResponse<DecisionDashboardData>>>('/reports/dashboard/decision', { params: { month }, signal })) },
  attendance(params: { month: string; page: number; size: number }, signal?: AbortSignal) { return unwrap(httpClient.get<Result<QualityResponse<ReportTableData>>>('/reports/attendance/monthly', { params, signal })) },
  salaryCost(params: { month: string; caliber: string; page: number; size: number }, signal?: AbortSignal) { return unwrap(httpClient.get<Result<QualityResponse<ReportTableData>>>('/reports/salary/cost', { params, signal })) },
  quality(params: { month: string; domain?: string; status?: string; page: number; size: number }, signal?: AbortSignal) { return unwrap(httpClient.get<Result<PageResult<QualityIssue>>>('/reports/data-quality/issues', { params, signal })) },
  ignoreIssue(id: Identifier, reason: string) { return unwrap(httpClient.post<Result<null>>(`/reports/data-quality/issues/${id}/ignore`, { reason })) },
  createExport(reportType: string, queryParams: Record<string, unknown>) { return unwrap(httpClient.post<Result<ExportTask>>('/reports/exports', { reportType, requestId: crypto.randomUUID(), queryParams })) },
  exportTask(id: Identifier, signal?: AbortSignal) { return unwrap(httpClient.get<Result<ExportTask>>(`/reports/exports/${id}`, { signal })) },
  retryExport(id: Identifier) { return unwrap(httpClient.post<Result<ExportTask>>(`/reports/exports/${id}/retry`)) },
}
