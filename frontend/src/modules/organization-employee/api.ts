import axios from 'axios'
import { ApiBusinessError, ApiError, httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'
import type { ChangeLog, Department, DepartmentManagerCandidate, EmployeeDetail, EmployeePage, EmployeeQuery, EmployeeTask, FieldPermissions, Id, OrganizationChildren, OrganizationSearchResult, OrganizationTree, Position } from './types'

export class OrganizationApiError extends Error { constructor(message: string, public readonly kind: 'forbidden' | 'conflict' | 'unavailable' | 'business') { super(message) } }
async function unwrap<T>(request: Promise<{ data: Result<T> }>): Promise<T> { try { return (await request).data.data } catch (error) { if (axios.isCancel(error)) throw error; if (error instanceof ApiBusinessError) { const conflict = /冲突|版本|已被修改/.test(error.message); throw new OrganizationApiError(error.message, conflict ? 'conflict' : 'business') } if (error instanceof ApiError) { const status = error.status; throw new OrganizationApiError(error.message, status === 401 || status === 403 ? 'forbidden' : !status || [502, 503, 504].includes(status) ? 'unavailable' : status === 409 ? 'conflict' : 'business') } if (axios.isAxiosError(error)) { const status = error.response?.status; const message = (error.response?.data as Partial<Result<unknown>> | undefined)?.message ?? `请求失败${status ? `（${status}）` : ''}`; throw new OrganizationApiError(message, status === 401 || status === 403 ? 'forbidden' : !error.response || [502, 503, 504].includes(status ?? 0) ? 'unavailable' : status === 409 ? 'conflict' : 'business') } throw error } }
export const organizationApi = {
  departments: (signal?: AbortSignal) => unwrap(httpClient.get<Result<Department[]>>('/v1/departments/tree', { signal })),
  department: (id: Id) => unwrap(httpClient.get<Result<Department>>(`/v1/departments/${id}`)),
  managerCandidates: (id: Id) => unwrap(httpClient.get<Result<DepartmentManagerCandidate[]>>(`/v1/departments/${id}/manager-candidates`)),
  setDepartmentManager: (id: Id, managerId?: Id) => unwrap(httpClient.put<Result<void>>(`/v1/departments/${id}/manager`, { managerId: managerId ?? null })),
  createDepartment: (payload: Record<string, unknown>) => unwrap(httpClient.post<Result<Department>>('/v1/departments', payload)),
  updateDepartment: (id: Id, payload: Record<string, unknown>) => unwrap(httpClient.put<Result<void>>(`/v1/departments/${id}`, payload)),
  moveDepartment: (id: Id, payload: Record<string, unknown>) => unwrap(httpClient.post<Result<void>>(`/v1/departments/${id}/move`, payload)),
  deleteDepartment: (id: Id) => unwrap(httpClient.delete<Result<void>>(`/v1/departments/${id}`)),
  previewMerge: (sourceId: Id, targetId: Id) => unwrap(httpClient.post<Result<{ sourceDept: { id: Id; name: string }; targetDept: { id: Id; name: string }; affectedEmployeeCount: number; childDeptCount: number; warnings: string[]; affectedEmployees: Array<{ employeeId: Id; employeeNo: string; name: string; sourcePositionId?: Id | null; sourcePositionName?: string | null; jobLevel?: string | null }> }>>('/v1/departments/merge/preview', { sourceId, targetId })),
  merge: (sourceId: Id, targetId: Id, employeePositionMappings: Array<{ employeeId: Id; targetPositionId: Id }>) => unwrap(httpClient.post<Result<{ migratedEmployees: number; sourceDeptName: string; targetDeptName: string }>>('/v1/departments/merge/execute', { sourceId, targetId, confirmed: true, employeePositionMappings })),
  tree: (signal?: AbortSignal) => unwrap(httpClient.get<Result<OrganizationTree>>('/v1/organization/tree', { params: { depth: 2, includeEmployees: true, loadMode: 'LAZY' }, signal })),
  children: (id: Id, cursor?: string, signal?: AbortSignal) => unwrap(httpClient.get<Result<OrganizationChildren>>(`/v1/organization/nodes/${id}/children`, { params: { cursor, size: 100 }, signal })),
  search: (keyword: string, signal?: AbortSignal) => unwrap(httpClient.get<Result<OrganizationSearchResult[]>>('/v1/organization/nodes/search', { params: { keyword, size: 20 }, signal })),
  updateOrder: (parentNodeId: Id, nodes: Array<{ nodeId: Id; sortOrder: number }>, version: string) => unwrap(httpClient.put<Result<void>>(`/v1/organization/nodes/${parentNodeId}/order`, { nodes, version })),
  positions: (params?: { departmentId?: Id; keyword?: string }, signal?: AbortSignal) => unwrap(httpClient.get<Result<Position[]>>('/v1/positions', { params, signal })),
  createPosition: (payload: Record<string, unknown>) => unwrap(httpClient.post<Result<Position>>('/v1/positions', payload)),
  updatePosition: (id: Id, payload: Record<string, unknown>) => unwrap(httpClient.put<Result<void>>(`/v1/positions/${id}`, payload)),
  deletePosition: (id: Id) => unwrap(httpClient.delete<Result<void>>(`/v1/positions/${id}`)),
  employees: (params: EmployeeQuery, signal?: AbortSignal) => unwrap(httpClient.get<Result<EmployeePage>>('/v1/employees', { params, signal, paramsSerializer: { indexes: null } })),
  employee: (id: Id, signal?: AbortSignal) => unwrap(httpClient.get<Result<EmployeeDetail>>(`/v1/employees/${id}`, { signal })),
  editableFields: (id: Id) => unwrap(httpClient.get<Result<FieldPermissions>>(`/v1/employees/${id}/editable-fields`)),
  updateEmployee: (id: Id, payload: { version: number; fields: Record<string, unknown> }) => unwrap(httpClient.put<Result<{ updatedFields: string[]; flowRequiredFields: string[]; version: number }>>(`/v1/employees/${id}`, payload)),
  updatePhone: (id: Id, payload: { phone: string; version: number; requestId: string }) => unwrap(httpClient.put<Result<{ updatedFields: string[]; flowRequiredFields: string[]; version: number }>>(`/v1/employees/${id}/phone`, payload)),
  changeLogs: (id: Id, page: number, signal?: AbortSignal) => unwrap(httpClient.get<Result<{ total: number; page: number; pageSize: number; records: ChangeLog[] }>>(`/v1/employees/${id}/change-logs`, { params: { page, pageSize: 20 }, signal })),
  importEmployees: (file: File, mode: string) => { const body = new FormData(); body.append('file', file); return unwrap(httpClient.post<Result<EmployeeTask>>('/v1/employees/import', body, { params: { mode } })) },
  importTask: (taskId: string, signal?: AbortSignal) => unwrap(httpClient.get<Result<EmployeeTask>>(`/v1/employees/import/${taskId}`, { signal })),
  exportEmployees: (query: EmployeeQuery) => unwrap(httpClient.post<Result<EmployeeTask>>('/v1/employees/export', query)),
  exportTask: (taskId: string, signal?: AbortSignal) => unwrap(httpClient.get<Result<EmployeeTask>>(`/v1/employees/export/${taskId}`, { signal })),
}
