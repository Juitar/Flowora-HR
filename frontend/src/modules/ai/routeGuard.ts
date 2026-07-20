const ALLOWED_PREFIXES = ['/dashboard', '/profile', '/approvals', '/attendance', '/me/attendance', '/salary', '/reports', '/organization', '/system', '/hr/flows']
const BASE_URL = 'https://flowora.local'

export function isAllowedAiRoute(route: string): boolean {
  if (!route.startsWith('/')) return false
  try {
    const parsed = new URL(route, BASE_URL)
    if (parsed.origin !== BASE_URL) return false
    return ALLOWED_PREFIXES.some((prefix) => parsed.pathname === prefix || parsed.pathname.startsWith(`${prefix}/`))
  } catch {
    return false
  }
}
