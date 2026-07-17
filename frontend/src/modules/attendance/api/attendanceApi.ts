import axios from 'axios'
import { ApiBusinessError, httpClient } from '../../../shared/http/client'
import type { Result } from '../../../shared/types/api'
import type {
  AttendanceGroup,
  AttendanceDepartmentCandidate,
  AttendanceEmployeeCandidate,
  AttendanceEmployeeSummary,
  AttendanceOverview,
  AttendanceApplicationResult,
  AttendanceGroupPayload,
  AttendanceRecord,
  CheckinPayload,
  CheckinResult,
  TodayCheckinStatus,
  EmployeeShift,
  EmployeeShiftPayload,
  Identifier,
  MonthlySummary,
  LeaveApplicationPayload,
  OvertimeApplicationPayload,
  RepairApplicationPayload,
  PageResult,
  WorkCalendarDay,
  WorkCalendarPayload,
} from '../types/attendance'

export class AttendanceApiError extends Error {
  constructor(message: string, public readonly kind: 'forbidden' | 'unavailable' | 'conflict' | 'business' | 'network') {
    super(message)
  }
}

async function unwrap<T>(request: Promise<{ data: Result<T> }>): Promise<T> {
  try {
    const response = await request
    return response.data.data
  } catch (error) {
    if (axios.isCancel(error)) throw error
    if (error instanceof ApiBusinessError) {
      if (error.code === 207001 || error.message.includes('无权')) throw new AttendanceApiError(error.message, 'forbidden')
      if (error.code === 201001 || error.message.includes('尚未装配')) throw new AttendanceApiError(error.message, 'unavailable')
      if (error.message.includes('冲突') || error.message.includes('锁定')) throw new AttendanceApiError(error.message, 'conflict')
      throw new AttendanceApiError(error.message, 'business')
    }
    if (axios.isAxiosError(error)) {
      const status = error.response?.status
      const message = (error.response?.data as Partial<Result<unknown>> | undefined)?.message
        ?? (status ? `请求失败（${status}）` : '无法连接后端服务')
      if (status === 401 || status === 403) throw new AttendanceApiError(message, 'forbidden')
      if (status === 409) throw new AttendanceApiError(message, 'conflict')
      if (!error.response || status === 502 || status === 503 || status === 504) {
        throw new AttendanceApiError(message, 'unavailable')
      }
      throw new AttendanceApiError(message, 'business')
    }
    throw new AttendanceApiError(error instanceof Error ? error.message : '请求失败', 'business')
  }
}

export const attendanceApi = {
  employeeCandidates(params: { keyword?: string; departmentIds?: Identifier[]; page: number; pageSize: number }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<AttendanceEmployeeCandidate>>>('/attendance/candidates/employees', { params, signal }))
  },
  departmentCandidates(params: { keyword?: string; departmentIds?: Identifier[]; page: number; pageSize: number }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<AttendanceDepartmentCandidate>>>('/attendance/candidates/departments', { params, signal }))
  },
  employeeSummaries(employeeIds: Identifier[], signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<AttendanceEmployeeSummary[]>>('/attendance/candidates/employee-summaries', { params: { employeeIds }, signal }))
  },
  overview(month: string, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<AttendanceOverview>>('/attendance/overview', { params: { month }, signal }))
  },
  checkin(payload: CheckinPayload) {
    return unwrap(httpClient.post<Result<CheckinResult>>('/attendance/checkin', payload))
  },
  todayCheckinStatus(signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<TodayCheckinStatus>>('/attendance/checkin/today', { signal }))
  },
  submitLeave(payload: LeaveApplicationPayload) {
    return unwrap(httpClient.post<Result<AttendanceApplicationResult>>('/attendance/leaves', payload))
  },
  submitOvertime(payload: OvertimeApplicationPayload) {
    return unwrap(httpClient.post<Result<AttendanceApplicationResult>>('/attendance/overtimes', payload))
  },
  submitRepair(payload: RepairApplicationPayload) {
    return unwrap(httpClient.post<Result<AttendanceApplicationResult>>('/attendance/repairs', payload))
  },
  groups(params: { page: number; size: number; status?: string; keyword?: string }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<AttendanceGroup>>>('/attendance/groups', { params, signal }))
  },
  updateGroup(id: Identifier, payload: AttendanceGroupPayload) {
    return unwrap(httpClient.put<Result<AttendanceGroup>>(`/attendance/groups/${id}`, payload))
  },
  createGroup(payload: AttendanceGroupPayload) {
    return unwrap(httpClient.post<Result<AttendanceGroup>>('/attendance/groups', payload))
  },
  calendar(month: string, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<WorkCalendarDay[]>>('/attendance/work-calendar', { params: { month }, signal }))
  },
  saveCalendar(payload: WorkCalendarPayload[]) {
    return unwrap(httpClient.post<Result<WorkCalendarDay[]>>('/attendance/work-calendar', payload))
  },
  updateCalendar(id: Identifier, payload: WorkCalendarPayload) {
    return unwrap(httpClient.put<Result<WorkCalendarDay>>(`/attendance/work-calendar/${id}`, payload))
  },
  shifts(params: { month: string; page: number; size: number }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<EmployeeShift>>>('/attendance/employee-shifts', { params, signal }))
  },
  createShift(payload: EmployeeShiftPayload) {
    return unwrap(httpClient.post<Result<EmployeeShift>>('/attendance/employee-shifts', payload))
  },
  updateShift(id: Identifier, payload: EmployeeShiftPayload) {
    return unwrap(httpClient.put<Result<EmployeeShift>>(`/attendance/employee-shifts/${id}`, payload))
  },
  records(params: { month: string; page: number; size: number }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<AttendanceRecord>>>('/attendance/records', { params, signal }))
  },
  monthly(params: { month: string; status?: string; page: number; size: number }, signal?: AbortSignal) {
    return unwrap(httpClient.get<Result<PageResult<MonthlySummary>>>('/attendance/summaries/monthly', { params, signal }))
  },
  generateMonthly(employeeId: Identifier, summaryMonth: string) {
    return unwrap(httpClient.post<Result<MonthlySummary>>('/attendance/summaries/monthly/generate', { employeeId, summaryMonth }))
  },
  reviewMonthly(id: Identifier, action: 'SUBMIT' | 'CONFIRM' | 'RETURN') {
    return unwrap(httpClient.post<Result<MonthlySummary>>(`/attendance/summaries/monthly/${id}/review`, { action }))
  },
}
