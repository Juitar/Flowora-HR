import { Segmented } from 'antd'
import type { ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main2.svg?react'
import { useAuthStore } from '../../auth/store'
import { attendancePermissions, hasAnyAttendancePermission } from '../permissions'

const links = [
  { to: '/attendance', label: '考勤总览' },
  { to: '/attendance/groups', label: '考勤组', permissions: attendancePermissions.groupManage },
  { to: '/attendance/calendar', label: '工作日历', permissions: attendancePermissions.calendarView },
  { to: '/attendance/shifts', label: '员工排班', permissions: attendancePermissions.shiftView },
  { to: '/attendance/records', label: '打卡记录', permissions: attendancePermissions.recordView },
  { to: '/attendance/monthly-summaries', label: '考勤月报', permissions: attendancePermissions.monthlyView },
]

export function AttendanceShell({ title, description, extra, children }: {
  title: string
  description: string
  extra?: ReactNode
  children: ReactNode
}) {
  const location = useLocation()
  const navigate = useNavigate()
  const permissions = useAuthStore((state) => state.permissions)
  const visibleLinks = links.filter((item) => !item.permissions || hasAnyAttendancePermission(permissions, item.permissions))
  return (
    <main className="attendance-page">
      <section className="attendance-hero" aria-labelledby="attendance-page-title">
        <div className="attendance-hero-copy">
          <span className="attendance-eyebrow">TIME &amp; ATTENDANCE</span>
          <h1 id="attendance-page-title">{title}</h1>
          <p>{description}</p>
          <nav className="attendance-nav" aria-label="考勤管理二级页面">
            <Segmented
              value={location.pathname}
              options={visibleLinks.map((item) => ({ value: item.to, label: item.label }))}
              onChange={(value) => navigate(String(value))}
            />
          </nav>
        </div>
        {extra && <div className="attendance-hero-extra">{extra}</div>}
        <div className="attendance-hero-art" aria-hidden="true"><HeroArtwork /></div>
      </section>
      {children}
    </main>
  )
}
