import axios from 'axios'
import { ApiBusinessError, httpClient } from '../../../shared/http/client'
import type { Result } from '../../../shared/types/api'
import type { Identifier, PageResult, SalaryAccount, SalaryAccountPayload, SalaryBatch, SalaryBatchDetails, SalaryDepartmentCandidate, SalaryEmployeeCandidate, SalaryItem, SalaryItemPayload, SalaryOverview } from '../types/salary'

export class SalaryApiError extends Error {
  constructor(message: string, public readonly kind: 'forbidden' | 'unavailable' | 'conflict' | 'business') { super(message) }
}

async function unwrap<T>(request: Promise<{ data: Result<T> }>): Promise<T> {
  try { return (await request).data.data }
  catch (error) {
    if (axios.isCancel(error)) throw error
    if (error instanceof ApiBusinessError) {
      if (error.code === 208005 || error.message.includes('无权')) throw new SalaryApiError(error.message, 'forbidden')
      if (error.code === 201001 || error.message.includes('尚未装配')) throw new SalaryApiError(error.message, 'unavailable')
      if (error.code === 208004 || error.message.includes('版本冲突')) throw new SalaryApiError(error.message, 'conflict')
      throw new SalaryApiError(error.message, 'business')
    }
    if (axios.isAxiosError(error)) {
      const status = error.response?.status
      const message = (error.response?.data as Partial<Result<unknown>> | undefined)?.message ?? (status ? `请求失败（${status}）` : '无法连接后端服务')
      if (status === 401 || status === 403) throw new SalaryApiError(message, 'forbidden')
      if (status === 409 || message.includes('版本冲突')) throw new SalaryApiError(message, 'conflict')
      if (!error.response || [502, 503, 504].includes(status ?? 0)) throw new SalaryApiError(message, 'unavailable')
      throw new SalaryApiError(message, 'business')
    }
    throw new SalaryApiError(error instanceof Error ? error.message : '请求失败', 'business')
  }
}

const requestId = () => crypto.randomUUID()

export const salaryApi = {
  overview(month: string, signal?: AbortSignal) { return unwrap(httpClient.get<Result<SalaryOverview>>('/salary/overview', { params: { month }, signal })) },
  employeeCandidates(params: { keyword?: string; page: number; pageSize: number }, signal?: AbortSignal) { return unwrap(httpClient.get<Result<PageResult<SalaryEmployeeCandidate>>>('/salary/candidates/employees', { params, signal })) },
  departmentCandidates(params: { keyword?: string; page: number; pageSize: number }, signal?: AbortSignal) { return unwrap(httpClient.get<Result<PageResult<SalaryDepartmentCandidate>>>('/salary/candidates/departments', { params, signal })) },
  accounts(params: { page: number; size: number; status?: string; keyword?: string }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<SalaryAccount>>>('/salary/accounts', { params, signal }))
  },
  updateAccount(id: Identifier, payload: SalaryAccountPayload) {
    return unwrap(httpClient.put<Result<SalaryAccount>>(`/salary/accounts/${id}`, payload))
  },
  createAccount(payload: SalaryAccountPayload) { return unwrap(httpClient.post<Result<SalaryAccount>>('/salary/accounts', payload)) },
  items(params: { accountId: Identifier; page: number; size: number; status?: string; keyword?: string }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<SalaryItem>>>('/salary/items', { params, signal }))
  },
  createItem(payload: SalaryItemPayload) { return unwrap(httpClient.post<Result<SalaryItem>>('/salary/items', payload)) },
  updateItem(id: Identifier, payload: SalaryItemPayload) { return unwrap(httpClient.put<Result<SalaryItem>>(`/salary/items/${id}`, payload)) },
  batches(params: { page: number; size: number; month?: string; status?: string }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<SalaryBatch>>>('/salary/batches', { params, signal }))
  },
  createBatch(payload: { salaryMonth: string; batchName: string; businessCode: string; employeeScope: string; employeeIds: Identifier[]; requestId: string }) { return unwrap(httpClient.post<Result<SalaryBatch>>('/salary/batches', payload)) },
  batchDetails(id: Identifier, signal?: AbortSignal) { return unwrap(httpClient.get<Result<SalaryBatchDetails>>(`/salary/batches/${id}/details`, { signal })) },
  calculate(id: Identifier, version: number, handlingRemark?: string) {
    return unwrap(httpClient.post<Result<SalaryBatch>>(`/salary/batches/${id}/calculate`, { version, handlingRemark: handlingRemark || null, requestId: requestId() }))
  },
  submit(id: Identifier, version: number) { return unwrap(httpClient.post<Result<SalaryBatch>>(`/salary/batches/${id}/submit`, { version, requestId: requestId() })) },
  publish(id: Identifier, version: number) { return unwrap(httpClient.post<Result<SalaryBatch>>(`/salary/batches/${id}/publish`, { version })) },
  markPaid(id: Identifier, version: number, paymentReference: string) { return unwrap(httpClient.post<Result<SalaryBatch>>(`/salary/batches/${id}/mark-paid`, { version, paymentReference })) },
  archive(id: Identifier, version: number) { return unwrap(httpClient.post<Result<SalaryBatch>>(`/salary/batches/${id}/archive`, { version })) },
  cancel(id: Identifier, version: number, reason: string) { return unwrap(httpClient.post<Result<SalaryBatch>>(`/salary/batches/${id}/cancel`, { version, reason, requestId: requestId() })) },
  deleteAdjustment(batchId: Identifier, adjustmentId: Identifier, version: number) { return unwrap(httpClient.delete<Result<null>>(`/salary/batches/${batchId}/adjustments/${adjustmentId}`, { params: { version } })) },
}
