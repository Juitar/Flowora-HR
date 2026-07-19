import type { ReportView } from '../types/report'

export type ExportReportType =
  | 'HR_OVERVIEW'
  | 'ATTENDANCE_MONTHLY'
  | 'COST_ANALYSIS'
  | 'SALARY_DETAIL'
  | 'SALARY_BANK_PAYMENT'

export type ExportReportOption = {
  value: ExportReportType
  label: string
  group: '人力概览' | '考勤' | '薪资'
  permission: 'report:hr:view' | 'report:attendance:export' | 'report:salary:export'
}

export const reportOptions: ExportReportOption[] = [
  { value: 'HR_OVERVIEW', label: 'HR 概览', group: '人力概览', permission: 'report:hr:view' },
  { value: 'ATTENDANCE_MONTHLY', label: '考勤月报', group: '考勤', permission: 'report:attendance:export' },
  { value: 'COST_ANALYSIS', label: '人力成本', group: '薪资', permission: 'report:salary:export' },
  { value: 'SALARY_DETAIL', label: '薪资明细', group: '薪资', permission: 'report:salary:export' },
  { value: 'SALARY_BANK_PAYMENT', label: '银行代发', group: '薪资', permission: 'report:salary:export' },
]

export const reportTypeLabels = Object.fromEntries(
  reportOptions.map((option) => [option.value, option.label]),
) as Record<string, string>

export function availableReportOptions(permissions: string[]) {
  return reportOptions.filter((option) => permissions.includes(option.permission))
}

export function preferredReportType(view: ReportView, options: ExportReportOption[]): ExportReportType {
  const preferred = view === 'hr' ? 'HR_OVERVIEW'
    : view === 'attendance' ? 'ATTENDANCE_MONTHLY'
      : view === 'salary' ? 'COST_ANALYSIS' : undefined
  return options.find((option) => option.value === preferred)?.value
    ?? options[0]?.value
    ?? 'HR_OVERVIEW'
}

export function isExportRetryable(errorCode?: string | null) {
  return errorCode !== 'EXPORT_AUTHORIZATION_EXPIRED'
}
