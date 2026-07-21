import { Segmented } from 'antd'
import type { ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main2.svg?react'
import { useAuthStore } from '../../auth/store'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'
import { AmountPrivacyToggle } from './AmountPrivacy'

const links = [
  { to: '/salary', label: '薪资总览' },
  { to: '/salary/accounts', label: '薪资账套', permissions: salaryPermissions.accountManage },
  { to: '/salary/batches', label: '算薪批次', permissions: salaryPermissions.batchList },
]

export function SalaryShell({ title, description, extra, children }: { title: string; description: string; extra?: ReactNode; children: ReactNode }) {
  const location = useLocation()
  const navigate = useNavigate()
  const permissions = useAuthStore((state) => state.permissions)
  const visibleLinks = links.filter((item) => !item.permissions || hasAnySalaryPermission(permissions, item.permissions))
  return <main className="salary-page">
    <section className="salary-hero" aria-labelledby="salary-title">
      <div className="salary-hero-copy"><span>PAYROLL WORKSPACE</span><h1 id="salary-title">{title}</h1><p>{description}</p><nav className="salary-nav" aria-label="薪资管理二级页面"><Segmented value={location.pathname} options={visibleLinks.map((item) => ({ value: item.to, label: item.label }))} onChange={(value) => navigate(String(value))} /></nav></div>
      <div className="salary-hero-extra"><div className="salary-hero-actions">{extra}<AmountPrivacyToggle /></div></div>
      <div className="salary-hero-art" aria-hidden="true"><HeroArtwork /></div>
    </section>
    {children}
  </main>
}
