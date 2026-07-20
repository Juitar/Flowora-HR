import { describe, expect, it } from 'vitest'
import { formatDateTime } from './formatDateTime'

describe('formatDateTime', () => {
  it('formats ISO timestamps used by the process overview', () => {
    expect(formatDateTime('2026-07-20T16:13:06')).toBe('2026-07-20 16:13:06')
  })

  it('uses a placeholder for missing values', () => {
    expect(formatDateTime()).toBe('--')
  })
})
