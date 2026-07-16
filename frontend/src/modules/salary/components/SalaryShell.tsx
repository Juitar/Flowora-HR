import { CalculatorOutlined, DollarOutlined, ProfileOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import type { ReactNode } from 'react'
import { Link, useLocation } from 'react-router-dom'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main2.svg?react'
import { useAuthStore } from '../../auth/store'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'
import { AmountPrivacyToggle } from './AmountPrivacy'

const links = [
  { to: '/salary', label: '薪资总览', icon: <DollarOutlined /> },
  { to: '/salary/accounts', label: '薪资账套', icon: <ProfileOutlined />, permissions: salaryPermissions.accountManage },
  { to: '/salary/batches', label: '算薪批次', icon: <CalculatorOutlined />, permissions: salaryPermissions.batchList },
]

export function SalaryShell({ title, description, extra, children }: { title: string; description: string; extra?: ReactNode; children: ReactNode }) {
  const location = useLocation()
  const permissions = useAuthStore((state) => state.permissions)
  const visibleLinks = links.filter((item) => !item.permissions || hasAnySalaryPermission(permissions, item.permissions))
  return <main className="salary-page">
    <section className="salary-hero" aria-labelledby="salary-title">
      <div className="salary-hero-copy"><span>PAYROLL WORKSPACE</span><h1 id="salary-title">{title}</h1><p>{description}</p><nav aria-label="薪资管理二级页面">{visibleLinks.map((item) => <Button key={item.to} type={location.pathname === item.to ? 'primary' : 'text'} icon={item.icon}><Link to={item.to}>{item.label}</Link></Button>)}</nav></div>
      <div className="salary-hero-extra"><div className="salary-hero-actions">{extra}<AmountPrivacyToggle /></div></div>
      <div className="salary-hero-art" aria-hidden="true"><HeroArtwork /></div>
    </section>
    {children}
  </main>
}
