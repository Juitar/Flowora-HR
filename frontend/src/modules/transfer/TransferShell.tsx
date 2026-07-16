import { FileAddOutlined, SwapOutlined, UserDeleteOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import type { ReactNode } from 'react'
import { Link, useLocation } from 'react-router-dom'
import HeroArtwork from '../../assets/illustrations/heroes/hero_main2.svg?react'
const links = [{ to: '/hr/flows', label: '流程总览', icon: <SwapOutlined /> }, { to: '/hr/flows/onboarding/new', label: '发起入职', icon: <FileAddOutlined /> }, { to: '/me/resignation-intents', label: '我的离职意向', icon: <UserDeleteOutlined /> }]
export function TransferShell({ title, description, extra, children }: { title: string; description: string; extra?: ReactNode; children: ReactNode }) { const location = useLocation(); return <main className="transfer-page"><section className="transfer-hero"><div className="transfer-hero-copy"><span>PEOPLE JOURNEY</span><h1>{title}</h1><p>{description}</p><nav aria-label="人事流程二级页面">{links.map((item) => <Button key={item.to} type={location.pathname === item.to ? 'primary' : 'text'} icon={item.icon}><Link to={item.to}>{item.label}</Link></Button>)}</nav></div>{extra && <div className="transfer-hero-extra">{extra}</div>}<div className="transfer-hero-art" aria-hidden="true"><HeroArtwork /></div></section>{children}</main> }
