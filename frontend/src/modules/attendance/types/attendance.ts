import type { Dayjs } from 'dayjs'

export type Identifier = string | number

export interface PageResult<T> {
  total: number
  page: number
  pageSize: number
  records: T[]
}

export interface AttendanceEmployeeCandidate {
  employeeId: Identifier
  employeeNo: string
  name: string
  departmentId: Identifier
  departmentName: string
  status: number
}

export interface AttendanceDepartmentCandidate {
  departmentId: Identifier
  departmentName: string
  status: string
}

export interface AttendanceEmployeeSummary {
  employeeId: Identifier
  employeeNo: string
  name: string
  departmentId: Identifier
  departmentName?: string | null
  employmentStatus: string
}

export interface AttendanceOverview {
  summaryMonth: string
  monthlyEmployeeCount: number
  actualWorkDays: number
  lateCount: number
  earlyLeaveCount: number
  absenceDays: number
  leaveDays: number
  overtimeHours: number
  statusDistribution: Array<{ status: string; value: number }>
  anomalyTrend: Array<{ date: string; value: number }>
  leaveTypeDistribution: Array<{ leaveType: string; hours: number }>
}

export interface AttendanceGroupScope {
  scopeType: string
  scopeId: Identifier
  effectiveStartDate: string
  effectiveEndDate?: string | null
}

export interface AttendancePoint {
  pointName: string
  longitude: number
  latitude: number
  radiusMeters: number
  status: string
}

export interface AttendanceGroup {
  id: Identifier
  groupName: string
  workType: string
  workStartTime?: string | null
  workEndTime?: string | null
  checkinStartTime?: string | null
  checkoutEndTime?: string | null
  flexibleMinutes?: number | null
  lateThresholdMinutes?: number | null
  earlyLeaveThresholdMinutes?: number | null
  needGps: boolean
  status: string
  createTime: string
  updateTime: string
  scopes: AttendanceGroupScope[]
  points: AttendancePoint[]
}

export interface AttendanceGroupPayload {
  groupName: string
  workType: string
  workStartTime?: string | null
  workEndTime?: string | null
  checkinStartTime?: string | null
  checkoutEndTime?: string | null
  flexibleMinutes: number
  lateThresholdMinutes: number
  earlyLeaveThresholdMinutes: number
  needGps: boolean
  status: string
  scopes: AttendanceGroupScope[]
  points: AttendancePoint[]
}

export interface WorkCalendarDay {
  id: Identifier
  calendarDate: string
  dayType: string
  holidayName?: string | null
  remark?: string | null
}

export interface WorkCalendarPayload {
  calendarDate: string
  dayType: string
  holidayName?: string | null
  remark?: string | null
}

export interface EmployeeShift {
  id: Identifier
  employeeId: Identifier
  shiftDate: string
  attendanceGroupId: Identifier
  shiftType: string
  onDutyTime?: string | null
  offDutyTime?: string | null
  status: string
  remark?: string | null
}

export interface EmployeeShiftPayload {
  employeeId: Identifier
  shiftDate: string
  attendanceGroupId: Identifier
  shiftType: string
  onDutyTime?: string | null
  offDutyTime?: string | null
  status: string
  remark?: string | null
}

export interface AttendanceRecord {
  id: Identifier
  employeeId: Identifier
  workDate: string
  checkType: string
  checkTime: string
  status: string
  abnormalReason?: string | null
}

export interface CheckinPayload {
  checkType: 'ON_DUTY' | 'OFF_DUTY'
  deviceId: string
  longitude: number
  latitude: number
}

export interface CheckinResult {
  checkRequired: boolean
  recordId?: Identifier | null
  status: string
  reason?: string | null
  checkTime: string
}

export interface TodayCheckinRecord {
  recordId: Identifier
  checkType: 'ON_DUTY' | 'OFF_DUTY'
  checkTime: string
  status: string
  abnormalReason?: string | null
}

export interface TodayCheckinStatus {
  workDate: string
  checkRequired: boolean
  reason?: 'NON_WORKDAY' | 'FIELD' | string | null
  nextAction: 'ON_DUTY' | 'OFF_DUTY' | 'COMPLETED' | 'NONE'
  onDuty?: TodayCheckinRecord | null
  offDuty?: TodayCheckinRecord | null
  workStartTime?: string | null
  workEndTime?: string | null
}

export interface MonthlySummary {
  id: Identifier
  employeeId: Identifier
  summaryMonth: string
  workDays: number
  actualWorkDays: number
  lateCount: number
  lateMinutes: number
  earlyLeaveCount: number
  earlyLeaveMinutes: number
  absenceDays: number
  leaveDays: number
  paidLeaveDays: number
  unpaidLeaveDays: number
  overtimeHours: number
  compTimeHours: number
  payableOvertimeHours: number
  status: string
  reviewerId?: Identifier | null
  reviewTime?: string | null
}

export interface GroupFormValues {
  groupName: string
  workType: string
  workStartTime?: Dayjs
  workEndTime?: Dayjs
  checkinStartTime?: Dayjs
  checkoutEndTime?: Dayjs
  flexibleMinutes: number
  lateThresholdMinutes: number
  earlyLeaveThresholdMinutes: number
  needGps: boolean
  points: AttendancePoint[]
  status: string
  scopeType?: 'EMPLOYEE' | 'DEPARTMENT'
  scopeIds?: Identifier[]
  effectiveStartDate?: Dayjs
  effectiveEndDate?: Dayjs
}

export interface AttendanceApplicationResult {
  id: Identifier
  businessCode: string
  approvalStatus: string
  processInstanceId?: Identifier | null
}

export interface LeaveApplicationPayload {
  leaveType: 'ANNUAL' | 'SICK' | 'PERSONAL' | 'MARRIAGE' | 'MATERNITY' | 'BEREAVEMENT' | 'COMP_TIME'
  startTime: string
  endTime: string
  durationHours: number
  reason: string
  attachmentId?: Identifier | null
  requestId: string
}

export interface OvertimeApplicationPayload {
  startTime: string
  endTime: string
  durationHours: number
  convertType: 'PAY' | 'COMP_TIME'
  reason: string
  requestId: string
}

export interface RepairApplicationPayload {
  workDate: string
  checkType: 'ON_DUTY' | 'OFF_DUTY'
  repairTime: string
  reason: string
  requestId: string
}

export type RemoteStatus = 'idle' | 'loading' | 'success' | 'empty' | 'forbidden' | 'unavailable' | 'error'

export interface RemoteState<T> {
  status: RemoteStatus
  data?: T
  message?: string
}
