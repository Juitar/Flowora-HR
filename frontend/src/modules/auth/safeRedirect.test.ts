import { describe, expect, it } from 'vitest'
import type { PermissionMenu } from './types'
import { safeRedirect } from './safeRedirect'

const menus: PermissionMenu[] = [{
  id: '1', permissionCode: 'menu:approval', name: '审批中心', path: '/approvals',
  component: null, icon: null, sortOrder: 1, children: [],
}]

describe('safeRedirect', () => {
  it('preserves an authorized local path and query', () => {
    expect(safeRedirect('/approvals?tab=mine', menus)).toBe('/approvals?tab=mine')
    expect(safeRedirect('/approvals/outbox', menus)).toBe('/approvals/outbox')
    expect(safeRedirect('/approvals/team/../outbox#detail', menus)).toBe('/approvals/outbox#detail')
  })

  it('rejects external and unauthorized redirects', () => {
    expect(safeRedirect('//evil.example/path', menus)).toBe('/dashboard')
    expect(safeRedirect('https://evil.example/path', menus)).toBe('/dashboard')
    expect(safeRedirect('/salary', menus)).toBe('/dashboard')
  })

  it('rejects normalized dot segments that escape an authorized menu path', () => {
    expect(safeRedirect('/approvals/../salary', menus)).toBe('/dashboard')
    expect(safeRedirect('/approvals/%2e%2e/salary', menus)).toBe('/dashboard')
  })
})
