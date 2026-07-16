import type { PermissionMenu } from '../../modules/auth/types'

export function hasAnyPermission(granted: string[], required: readonly string[]): boolean {
  return required.length > 0 && required.some((permission) => granted.includes(permission))
}

export function hasMenuPath(menus: PermissionMenu[], path: string): boolean {
  return menus.some((menu) => menu.path === path || hasMenuPath(menu.children, path))
}
