import { CalendarOutlined, ClockCircleOutlined, FileSearchOutlined, ScheduleOutlined, TeamOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import type { ReactNode } from 'react'
import { Link, useLocation } from 'react-router-dom'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main2.svg?react'
import { useAuthStore } from '../../auth/store'
import { hasAnyPermission } from '../../../shared/auth/access'

const links = [
  { to: '/attendance', label: '考勤总览', icon: <ClockCircleOutlined />, permissions: [] },
  { to: '/attendance/groups', label: '考勤组', icon: <TeamOutlined />, permissions: ['att:group:manage'] },
  { to: '/attendance/calendar', label: '工作日历', icon: <CalendarOutlined />, permissions: ['att:group:manage'] },
  { to: '/attendance/shifts', label: '员工排班', icon: <ScheduleOutlined />, permissions: ['att:group:manage'] },
  { to: '/attendance/records', label: '打卡记录', icon: <FileSearchOutlined />, permissions: ['att:record:view'] },
  { to: '/attendance/monthly-summaries', label: '考勤月报', icon: <CalendarOutlined />, permissions: ['att:summary:review'] },
]

export function AttendanceShell({ title, description, extra, children }: {
  title: string
  description: string
  extra?: ReactNode
  children: ReactNode
}) {
  const location = useLocation()
  const permissions = useAuthStore((state) => state.permissions)
  return (
    <main className="attendance-page">
      <section className="attendance-hero" aria-labelledby="attendance-page-title">
        <div className="attendance-hero-copy">
          <span className="attendance-eyebrow">TIME &amp; ATTENDANCE</span>
          <h1 id="attendance-page-title">{title}</h1>
          <p>{description}</p>
          <nav className="attendance-nav" aria-label="考勤管理二级页面">
            {links.filter((item) => item.permissions.length === 0 || hasAnyPermission(permissions, item.permissions)).map((item) => {
              const active = location.pathname === item.to
              return <Button key={item.to} type={active ? 'primary' : 'text'} icon={item.icon}><Link to={item.to}>{item.label}</Link></Button>
            })}
          </nav>
        </div>
        {extra && <div className="attendance-hero-extra">{extra}</div>}
        <div className="attendance-hero-art" aria-hidden="true"><HeroArtwork /></div>
      </section>
      {children}
    </main>
  )
}
