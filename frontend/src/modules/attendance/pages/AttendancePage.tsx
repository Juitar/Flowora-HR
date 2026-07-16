import { Navigate, Route, Routes } from 'react-router-dom'
import AttendanceOverviewPage from './AttendanceOverviewPage'
import AttendanceGroupsPage from './AttendanceGroupsPage'
import AttendanceCalendarPage from './AttendanceCalendarPage'
import AttendanceShiftsPage from './AttendanceShiftsPage'
import AttendanceRecordsPage from './AttendanceRecordsPage'
import AttendanceMonthlyPage from './AttendanceMonthlyPage'
import { AccessGuard } from '../../../shared/components/AccessGuard'
import '../styles/attendance.css'

export default function AttendancePage() {
  return (
    <Routes>
      <Route index element={<AttendanceOverviewPage />} />
      <Route path="groups" element={<AccessGuard anyOf={['att:group:manage']}><AttendanceGroupsPage /></AccessGuard>} />
      <Route path="calendar" element={<AccessGuard anyOf={['att:group:manage']}><AttendanceCalendarPage /></AccessGuard>} />
      <Route path="shifts" element={<AccessGuard anyOf={['att:group:manage']}><AttendanceShiftsPage /></AccessGuard>} />
      <Route path="records" element={<AccessGuard anyOf={['att:record:view']}><AttendanceRecordsPage /></AccessGuard>} />
      <Route path="monthly-summaries" element={<AccessGuard anyOf={['att:summary:review']}><AttendanceMonthlyPage /></AccessGuard>} />
      <Route path="*" element={<Navigate to="/attendance" replace />} />
    </Routes>
  )
}
