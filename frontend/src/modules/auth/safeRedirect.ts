import type { PermissionMenu } from './types'

const REDIRECT_BASE = 'https://flowora.invalid'

export function safeRedirect(requested: string | null, menus: PermissionMenu[]): string {
  if (!requested || !requested.startsWith('/') || requested.startsWith('//')) return '/dashboard'
  const target = parseLocalUrl(requested)
  if (!target) return '/dashboard'
  const allowedPaths = menus.flatMap(function flatten(menu): string[] {
    const path = menu.path ? parseLocalUrl(menu.path)?.pathname : null
    return [...(path ? [path] : []), ...menu.children.flatMap(flatten)]
  })
  return allowedPaths.some((allowed) => target.pathname === allowed || target.pathname.startsWith(`${allowed}/`))
    ? `${target.pathname}${target.search}${target.hash}`
    : '/dashboard'
}

function parseLocalUrl(value: string): URL | null {
  try {
    const parsed = new URL(value, REDIRECT_BASE)
    return parsed.origin === REDIRECT_BASE ? parsed : null
  } catch {
    return null
  }
}
