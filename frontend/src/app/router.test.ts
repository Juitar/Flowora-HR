import { describe, expect, it } from 'vitest'
import { matchRoutes } from 'react-router-dom'
import { profilePaths, profileViewFromPathname, transferFlowRoute } from './routePaths'

describe('transfer flow route', () => {
  it('assigns process detail URLs to the transfer route', () => {
    const matches = matchRoutes([{ path: transferFlowRoute }], '/hr/flows/process-100')

    expect(matches?.[0].route.path).toBe(transferFlowRoute)
  })
})

describe('profile subroutes', () => {
  it('uses pathname-based routes for each personal workspace', () => {
    const routes = [{ path: '/profile/*' }]

    expect(matchRoutes(routes, profilePaths.attendance)?.[0].route.path).toBe('/profile/*')
    expect(profileViewFromPathname(profilePaths.attendance)).toBe('attendance')
    expect(profileViewFromPathname(profilePaths.info)).toBe('info')
    expect(profileViewFromPathname(profilePaths.payslips)).toBe('payslips')
  })

  it('does not treat legacy query parameters as a profile subroute', () => {
    expect(profileViewFromPathname('/profile')).toBe('home')
  })
})
