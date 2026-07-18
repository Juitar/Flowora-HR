import type { ReactNode } from 'react'
import { OrganizationBanner } from './OrganizationBanner'

export function OrganizationShell({ title, description, extra, children }: { title: string; description: string; extra?: ReactNode; children: ReactNode }) {
  return <main className="organization-page">
    <OrganizationBanner title={title} description={description} extra={extra} />
    {children}
  </main>
}
