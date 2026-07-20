import type { ReactNode } from 'react'
import { useLocation } from 'react-router-dom'
import { TransferBanner } from './TransferBanner'

export function TransferShell({ title, description, extra, children, showNavigation }: { title: string; description: string; extra?: ReactNode; children: ReactNode; showNavigation?: boolean }) {
  const { pathname } = useLocation()
  return <main className="transfer-page">
    <TransferBanner title={title} description={description} extra={extra} showNavigation={showNavigation ?? pathname !== '/me/resignation-intents'} />
    {children}
  </main>
}
