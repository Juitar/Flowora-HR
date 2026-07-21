import { Alert } from 'antd'
import type { ReactNode } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import AttendanceOverviewPage from './AttendanceOverviewPage'
import AttendanceGroupsPage from './AttendanceGroupsPage'
import AttendanceCalendarPage from './AttendanceCalendarPage'
import AttendanceShiftsPage from './AttendanceShiftsPage'
import AttendanceRecordsPage from './AttendanceRecordsPage'
import AttendanceMonthlyPage from './AttendanceMonthlyPage'
import '../styles/attendance.css'
import { useAuthStore } from '../../auth/store'
import { AttendanceShell } from '../components/AttendanceShell'
import { attendancePermissions, hasAnyAttendancePermission } from '../permissions'

function PermissionRoute({ anyOf, children }: { anyOf: readonly string[]; children: ReactNode }) {
  const permissions = useAuthStore((state) => state.permissions)
  if (hasAnyAttendancePermission(permissions, anyOf)) return children
  return <AttendanceShell title="无权访问" description="该二级页面未授予当前账号。权限为空或不匹配时，页面会按安全默认拒绝访问。">
    <Alert showIcon type="warning" message="缺少页面权限" description="请联系权限负责人分配对应权限，重新登录后再访问。" />
  </AttendanceShell>
}

export default function AttendancePage() {
  return (
    <Routes>
      <Route index element={<AttendanceOverviewPage />} />
      <Route path="groups" element={<PermissionRoute anyOf={attendancePermissions.groupManage}><AttendanceGroupsPage /></PermissionRoute>} />
      <Route path="calendar" element={<PermissionRoute anyOf={attendancePermissions.calendarView}><AttendanceCalendarPage /></PermissionRoute>} />
      <Route path="shifts" element={<PermissionRoute anyOf={attendancePermissions.shiftView}><AttendanceShiftsPage /></PermissionRoute>} />
      <Route path="records" element={<PermissionRoute anyOf={attendancePermissions.recordView}><AttendanceRecordsPage /></PermissionRoute>} />
      <Route path="monthly-summaries" element={<PermissionRoute anyOf={attendancePermissions.monthlyView}><AttendanceMonthlyPage /></PermissionRoute>} />
      <Route path="*" element={<Navigate to="/attendance" replace />} />
    </Routes>
  )
}
