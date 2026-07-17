export const transferFlowRoute = '/hr/flows/*'

export const profilePaths = {
  home: '/profile',
  info: '/profile/info',
  attendance: '/profile/attendance',
  payslips: '/profile/payslips',
  security: '/profile/security',
  applications: '/profile/applications',
} as const

export type ProfileView = keyof typeof profilePaths

export function profileViewFromPathname(pathname: string): ProfileView {
  return (Object.entries(profilePaths) as Array<[ProfileView, string]>).find(([, path]) => pathname === path)?.[0] ?? 'home'
}
