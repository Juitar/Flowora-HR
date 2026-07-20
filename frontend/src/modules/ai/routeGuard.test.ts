import { describe, expect, it } from 'vitest'
import { isAllowedAiRoute } from './routeGuard'

describe('AI controlled navigation', () => {
  it('allows an approval detail route with controlled query parameters', () => {
    expect(isAllowedAiRoute('/approvals?tab=mine&instanceId=99')).toBe(true)
  })

  it('rejects unregistered and external routes', () => {
    expect(isAllowedAiRoute('/unknown?next=/approvals')).toBe(false)
    expect(isAllowedAiRoute('//example.com/approvals')).toBe(false)
  })
})
