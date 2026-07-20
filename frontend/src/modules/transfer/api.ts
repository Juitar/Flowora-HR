import axios from 'axios'
import { ApiBusinessError, httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'
import type { ExportTask, Id, JobTransferReportCandidate, JobTransferRequest, OnboardingImportTask, OnboardingRequest, PageResult, RegularizationCandidate, RegularizationRequest, ResignationCandidate, ResignationIntent, ResignationRequest, TransferAction, TransferActionResult, TransferCreateResult, TransferDetail, TransferListItem, TransferQuery } from './types'
export class TransferApiError extends Error { constructor(message: string, public readonly kind: 'forbidden' | 'conflict' | 'unavailable' | 'business') { super(message) } }
async function unwrap<T>(request: Promise<{ data: Result<T> }>): Promise<T> { try { return (await request).data.data } catch (error) { if (axios.isCancel(error)) throw error; if (error instanceof ApiBusinessError) throw new TransferApiError(error.message, /冲突|版本/.test(error.message) ? 'conflict' : 'business'); if (axios.isAxiosError(error)) { const status = error.response?.status; const message = (error.response?.data as Partial<Result<unknown>> | undefined)?.message ?? `请求失败${status ? `（${status}）` : ''}`; throw new TransferApiError(message, status === 401 || status === 403 ? 'forbidden' : status === 409 ? 'conflict' : !error.response || [502, 503, 504].includes(status ?? 0) ? 'unavailable' : 'business') } throw error } }
const requestId = () => crypto.randomUUID()
export const transferApi = {
  onboardingDepartments: () => unwrap(httpClient.get<Result<Array<{ departmentId: string; departmentName: string; status: string }>>>('/v1/transfers/references/departments')),
  jobTransferDepartments: () => unwrap(httpClient.get<Result<Array<{ departmentId: string; departmentName: string; status: string }>>>('/v1/transfers/references/job-transfer-departments')),
  jobTransferReportCandidate: (departmentId: Id, employeeId: Id, signal?: AbortSignal) => unwrap(httpClient.get<Result<JobTransferReportCandidate>>('/v1/transfers/references/job-transfer-report', { params: { departmentId, employeeId }, signal })),
  list: (params: TransferQuery, signal?: AbortSignal) => unwrap(httpClient.get<Result<PageResult<TransferListItem>>>('/v1/transfers', { params, signal })),
  detail: (id: Id, signal?: AbortSignal) => unwrap(httpClient.get<Result<TransferDetail>>(`/v1/transfers/${id}`, { signal })),
  timeline: (id: Id, signal?: AbortSignal) => unwrap(httpClient.get<Result<TransferDetail['timeline']>>(`/v1/transfers/${id}/timeline`, { signal })),
  pendingProbation: (signal?: AbortSignal) => unwrap(httpClient.get<Result<TransferListItem[]>>('/v1/transfers/pending-probation', { signal })),
  regularizationCandidates: (signal?: AbortSignal) => unwrap(httpClient.get<Result<RegularizationCandidate[]>>('/v1/transfers/references/probation-employees', { signal })),
  resignationCandidates: (involuntary: boolean, keyword?: string, signal?: AbortSignal) => unwrap(httpClient.get<Result<ResignationCandidate[]>>('/v1/transfers/references/resignation-employees', { params: { involuntary, keyword }, signal })),
  onboarding: (payload: OnboardingRequest) => unwrap(httpClient.post<Result<TransferCreateResult>>('/v1/transfers/onboarding', { ...payload, requestId: requestId() })),
  importOnboarding: (file: File) => { const body = new FormData(); body.append('file', file); return unwrap(httpClient.post<Result<OnboardingImportTask>>('/v1/transfers/onboarding/import', body)) },
  onboardingImportTask: (taskId: string, signal?: AbortSignal) => unwrap(httpClient.get<Result<OnboardingImportTask>>(`/v1/transfers/onboarding/import/${taskId}`, { signal })),
  regularization: (payload: RegularizationRequest) => unwrap(httpClient.post<Result<TransferCreateResult>>('/v1/transfers/regularization', { ...payload, requestId: requestId() })),
  transfer: (payload: JobTransferRequest) => unwrap(httpClient.post<Result<TransferCreateResult>>('/v1/transfers/transfer', { ...payload, requestId: requestId() })),
  resignation: (payload: ResignationRequest) => unwrap(httpClient.post<Result<TransferCreateResult>>('/v1/transfers/resignation', { ...payload, resignType: payload.resignType ?? payload.resignReason, requestId: requestId() })),
  action: (id: Id, action: Exclude<TransferAction, 'resubmit' | 'confirm-onboard'>, version: number, reason?: string) => { const payload = { version, reason, requestId: requestId() }; return action === 'delete' ? unwrap(httpClient.delete<Result<TransferActionResult>>(`/v1/transfers/${id}`, { data: payload })) : unwrap(httpClient.post<Result<TransferActionResult>>(`/v1/transfers/${id}/${action}`, payload)) },
  delete: (id: Id, version: number) => unwrap(httpClient.delete<Result<TransferActionResult>>(`/v1/transfers/${id}`, { data: { version, requestId: requestId() } })),
  resubmit: (id: Id, version: number, reason?: string) => unwrap(httpClient.post<Result<TransferCreateResult>>(`/v1/transfers/${id}/resubmit`, { version, reason, requestId: requestId() })),
  confirmOnboard: (id: Id, actualHireDate: string, version: number) => unwrap(httpClient.post<Result<{ employeeId: Id; employeeNo: string; accountStatus: string; message: string }>>(`/v1/transfers/${id}/confirm-onboard`, { actualHireDate, version, requestId: requestId() })),
  createExport: (query: TransferQuery) => unwrap(httpClient.post<Result<ExportTask>>('/v1/transfers/export', query, { params: { requestId: requestId() } })),
  exportTask: (taskId: string, signal?: AbortSignal) => unwrap(httpClient.get<Result<ExportTask>>(`/v1/transfers/export/${taskId}`, { signal })),
  myIntents: (page: number, signal?: AbortSignal) => unwrap(httpClient.get<Result<PageResult<ResignationIntent>>>('/v1/resignation-intents/my', { params: { page, pageSize: 20 }, signal })),
  pendingIntents: (page: number, signal?: AbortSignal) => unwrap(httpClient.get<Result<PageResult<ResignationIntent>>>('/v1/resignation-intents/pending', { params: { page, pageSize: 20 }, signal })),
  createIntent: (payload: Record<string, unknown>) => unwrap(httpClient.post<Result<ResignationIntent>>('/v1/resignation-intents', { ...payload, requestId: requestId() })),
  cancelIntent: (id: Id, version: number, reason?: string) => unwrap(httpClient.post<Result<ResignationIntent>>(`/v1/resignation-intents/${id}/cancel`, { version, reason, requestId: requestId() })),
  rejectIntent: (id: Id, version: number, hrRemark: string) => unwrap(httpClient.post<Result<ResignationIntent>>(`/v1/resignation-intents/${id}/reject`, { version, hrRemark, requestId: requestId() })),
  convertIntent: (id: Id, payload: Record<string, unknown>) => unwrap(httpClient.post<Result<TransferCreateResult>>(`/v1/resignation-intents/${id}/convert`, { ...payload, resignType: payload.resignType ?? payload.resignReason, requestId: requestId() })),
}
