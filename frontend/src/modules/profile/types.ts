export type EditableProfile = {
  email?: string | null
  currentAddress?: string | null
  birthday?: string | null
  emergencyContact?: string | null
  emergencyPhone?: string | null
}

export type ProfileData = {
  employeeId: string
  employeeNo?: string
  accountStatus?: string
  status?: string | number
  hireDate?: string
  version: number
  personalInfo?: EditableProfile & { name?: string; phone?: string; gender?: number }
  workInfo?: { jobLevel?: string; workLocation?: string; effectiveStartDate?: string }
}

export type AttendanceRecord = {
  id: string
  workDate: string
  checkType: string
  checkTime?: string
  status: string
  abnormalReason?: string
}

export type AttendanceData = {
  month: string
  records: AttendanceRecord[]
  leaveBalances: Array<{ leaveType: string; totalHours?: number; usedHours?: number; remainingHours?: number }>
  monthlySummary: MonthlyAttendanceSummary | null
}

export type MonthlyAttendanceSummary = {
  scheduledWorkDays?: number
  actualWorkDays?: number
  lateCount?: number
  lateMinutes?: number
  earlyLeaveCount?: number
  earlyLeaveMinutes?: number
  leaveDays?: number
  overtimeHours?: number
  absenceDays?: number
  compTimeHours?: number
  status?: string
}

export type Payslip = {
  id: string
  salaryMonth: string
  netSalary?: number
  publishStatus: string
  firstReadTime?: string | null
}

export type PayslipDetail = Payslip & {
  payslipId: string
  grossSalary?: number
  deductionAmount?: number
  taxAmount?: number
  items?: Array<{ itemName?: string; itemCode?: string; amount?: number; itemType?: string }>
}

export type LoginLog = {
  id: string
  loginIp?: string
  userAgent?: string
  loginResult?: string
  failReason?: string | null
  loginTime?: string
}

export type Preference = {
  dashboardLayout?: string | null
  notifyPreferences?: string | null
  theme?: string | null
  version?: number | null
}
