import { ApartmentOutlined, TeamOutlined, UserOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import type { ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import OrganizationHeroArtwork from '../../assets/illustrations/heroes/hero_main.svg?react'

const links = [
  { to: '/organization', label: '组织概览', icon: <TeamOutlined /> },
  { to: '/organization/tree', label: '组织架构', icon: <ApartmentOutlined /> },
  { to: '/organization/employees', label: '员工名录', icon: <UserOutlined /> },
  { to: '/organization/positions', label: '职位管理', icon: <ApartmentOutlined /> },
]

type OrganizationBannerProps = {
  title: string
  description: string
  extra?: ReactNode
  headingLevel?: 1 | 2
}

export function OrganizationBanner({ title, description, extra, headingLevel = 1 }: OrganizationBannerProps) {
  const location = useLocation()
  const navigate = useNavigate()
  const Heading = headingLevel === 1 ? 'h1' : 'h2'
  const titleId = `organization-banner-title-${headingLevel}`

  return <section className="organization-banner" aria-labelledby={titleId}>
    <div className="organization-banner-copy">
      <span>PEOPLE & ORGANIZATION</span>
      <Heading id={titleId}>{title}</Heading>
      <p>{description}</p>
      <nav className="organization-banner-actions" aria-label="组织与员工管理页面入口">
        {links.map((item) => <Button key={item.to} type={location.pathname === item.to ? 'primary' : 'default'} icon={item.icon} onClick={() => navigate(item.to)}>{item.label}</Button>)}
      </nav>
    </div>
    {extra && <div className="organization-banner-extra">{extra}</div>}
    <div className="organization-banner-art" aria-hidden="true"><OrganizationHeroArtwork /></div>
  </section>
}
