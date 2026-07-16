import type { PermissionMenu } from './types'

export function safeRedirect(requested: string | null, menus: PermissionMenu[]): string {
  if (!requested || !requested.startsWith('/') || requested.startsWith('//')) return '/dashboard'
  const pathname = requested.split(/[?#]/, 1)[0]
  const allowedPaths = menus.flatMap(function flatten(menu): string[] {
    return [...(menu.path ? [menu.path] : []), ...menu.children.flatMap(flatten)]
  })
  return allowedPaths.some((allowed) => pathname === allowed || pathname.startsWith(`${allowed}/`))
    ? requested
    : '/dashboard'
}
