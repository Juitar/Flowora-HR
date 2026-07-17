import { useMemo } from 'react'
import { attendanceApi } from '../api/attendanceApi'
import { useAttendanceQuery } from './useAttendanceQuery'
import type { AttendanceEmployeeSummary, Identifier } from '../types/attendance'

export function useEmployeeSummaries(employeeIds: Identifier[]) {
  const key = [...new Set(employeeIds.map(String))].sort().join(',')
  const query = useAttendanceQuery((signal) => key ? attendanceApi.employeeSummaries(key.split(','), signal) : Promise.resolve([]), [key])
  const byId = useMemo(() => new Map<string, AttendanceEmployeeSummary>((query.state.data ?? []).map((item) => [String(item.employeeId), item])), [query.state.data])
  return { ...query, byId }
}

export function employeeLabel(summary: AttendanceEmployeeSummary | undefined, employeeId: Identifier, loading = false) {
  if (!summary && loading) return { primary: '员工信息加载中…', secondary: '正在获取姓名、工号与部门' }
  if (!summary) return { primary: String(employeeId), secondary: '档案摘要不可用' }
  return { primary: summary.name, secondary: `${summary.employeeNo} · ${summary.departmentName ?? `部门 ${String(summary.departmentId)}`}` }
}
