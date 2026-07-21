import { describe, expect, it } from 'vitest'
import { canUseTransferOverviewCacheFallback, transferOverviewCacheKey } from './transferOverviewCache'

describe('transfer overview cache', () => {
  it('scopes cache keys to the current identity', () => {
    const query = { page: 1, size: 20, sortField: 'updateTime', sortOrder: 'DESC' as const }
    expect(transferOverviewCacheKey(query, 'user-1:1')).not.toBe(transferOverviewCacheKey(query, 'user-2:1'))
  })

  it('uses cache only for recoverable failures, never forbidden responses', () => {
    expect(canUseTransferOverviewCacheFallback('error', true)).toBe(true)
    expect(canUseTransferOverviewCacheFallback('unavailable', true)).toBe(true)
    expect(canUseTransferOverviewCacheFallback('forbidden', true)).toBe(false)
    expect(canUseTransferOverviewCacheFallback('error', false)).toBe(false)
  })
})
