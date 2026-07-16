import { Navigate, Route, Routes } from 'react-router-dom'
import AttendanceOverviewPage from './AttendanceOverviewPage'
import AttendanceGroupsPage from './AttendanceGroupsPage'
import AttendanceCalendarPage from './AttendanceCalendarPage'
import AttendanceShiftsPage from './AttendanceShiftsPage'
import AttendanceRecordsPage from './AttendanceRecordsPage'
import AttendanceMonthlyPage from './AttendanceMonthlyPage'
import '../styles/attendance.css'

export default function AttendancePage() {
  return (
    <Routes>
      <Route index element={<AttendanceOverviewPage />} />
      <Route path="groups" element={<AttendanceGroupsPage />} />
      <Route path="calendar" element={<AttendanceCalendarPage />} />
      <Route path="shifts" element={<AttendanceShiftsPage />} />
      <Route path="records" element={<AttendanceRecordsPage />} />
      <Route path="monthly-summaries" element={<AttendanceMonthlyPage />} />
      <Route path="*" element={<Navigate to="/attendance" replace />} />
    </Routes>
  )
}
