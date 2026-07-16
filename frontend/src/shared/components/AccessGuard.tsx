import type { ReactNode } from 'react'
import { useAuthStore } from '../../modules/auth/store'
import { hasAnyPermission, hasMenuPath } from '../auth/access'
import { ScaffoldPage } from './ScaffoldPage'

export function AccessGuard({ menuPath, anyOf = [], children }: {
  menuPath?: string
  anyOf?: readonly string[]
  children: ReactNode
}) {
  const menus = useAuthStore((state) => state.menus)
  const permissions = useAuthStore((state) => state.permissions)
  const menuAllowed = !menuPath || hasMenuPath(menus, menuPath)
  const permissionAllowed = anyOf.length === 0 || hasAnyPermission(permissions, anyOf)

  if (!menuAllowed || !permissionAllowed) {
    return <ScaffoldPage page={{
      title: '无权访问',
      eyebrow: '403',
      description: '当前账号没有该页面权限。',
      kind: 'workspace',
    }} />
  }
  return children
}
