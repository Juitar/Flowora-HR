import type { ReactNode } from 'react'
import { TransferBanner } from './TransferBanner'

export function TransferShell({ title, description, extra, children }: { title: string; description: string; extra?: ReactNode; children: ReactNode }) {
  return <main className="transfer-page">
    <TransferBanner title={title} description={description} extra={extra} />
    {children}
  </main>
}
