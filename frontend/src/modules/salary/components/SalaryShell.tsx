import { CalculatorOutlined, DollarOutlined, ProfileOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import type { ReactNode } from 'react'
import { Link, useLocation } from 'react-router-dom'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main2.svg?react'

const links = [
  { to: '/salary', label: '薪资总览', icon: <DollarOutlined /> },
  { to: '/salary/accounts', label: '薪资账套', icon: <ProfileOutlined /> },
  { to: '/salary/batches', label: '算薪批次', icon: <CalculatorOutlined /> },
]

export function SalaryShell({ title, description, extra, children }: { title: string; description: string; extra?: ReactNode; children: ReactNode }) {
  const location = useLocation()
  return <main className="salary-page">
    <section className="salary-hero" aria-labelledby="salary-title">
      <div className="salary-hero-copy"><span>PAYROLL WORKSPACE</span><h1 id="salary-title">{title}</h1><p>{description}</p><nav aria-label="薪资管理二级页面">{links.map((item) => <Button key={item.to} type={location.pathname === item.to ? 'primary' : 'text'} icon={item.icon}><Link to={item.to}>{item.label}</Link></Button>)}</nav></div>
      {extra && <div className="salary-hero-extra">{extra}</div>}
      <div className="salary-hero-art" aria-hidden="true"><HeroArtwork /></div>
    </section>
    {children}
  </main>
}
