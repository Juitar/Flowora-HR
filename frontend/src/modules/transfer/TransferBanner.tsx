import { FileAddOutlined, SwapOutlined, UserDeleteOutlined, UserSwitchOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import type { ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import HeroArtwork from '../../assets/illustrations/heroes/hero_main.svg?react'
import { useAuthStore } from '../auth/store'
import { visibleTransferNavigationItems } from './transferNavigation'

const links = [
  { to: '/hr/flows', label: '流程总览', icon: <SwapOutlined /> },
  { to: '/hr/flows/onboarding/new', label: '发起入职', icon: <FileAddOutlined /> },
  { to: '/hr/flows/onboarding/import', label: '批量入职', icon: <FileAddOutlined /> },
  { to: '/hr/flows/regularization/new', label: '发起转正', icon: <UserSwitchOutlined /> },
  { to: '/hr/flows/transfer/new', label: '发起调岗', icon: <SwapOutlined /> },
  { to: '/hr/flows/resignation/new', label: '发起离职', icon: <UserDeleteOutlined /> },
  { to: '/hr/resignation-intents', label: '待处理离职意向', icon: <UserDeleteOutlined /> },
]

type TransferBannerProps = { title: string; description: string; extra?: ReactNode; showNavigation?: boolean }

export function TransferBanner({ title, description, extra, showNavigation = true }: TransferBannerProps) {
  const location = useLocation()
  const navigate = useNavigate()
  const permissions = useAuthStore((state) => state.permissions)
  const visibleLinks = visibleTransferNavigationItems(permissions)
  return <section className="transfer-banner" aria-labelledby="transfer-banner-title">
    <div className="transfer-banner-copy"><span>PEOPLE JOURNEY</span><h1 id="transfer-banner-title">{title}</h1><p>{description}</p>{showNavigation && <nav className="transfer-banner-actions" aria-label="人事流程页面入口">{visibleLinks.map((item) => <Button key={item.to} type={location.pathname === item.to ? 'primary' : 'default'} icon={links.find((link) => link.to === item.to)?.icon} onClick={() => navigate(item.to)}>{item.label}</Button>)}</nav>}</div>
    {extra && <div className="transfer-banner-extra">{extra}</div>}
    <div className="transfer-banner-art" aria-hidden="true"><HeroArtwork /></div>
  </section>
}
