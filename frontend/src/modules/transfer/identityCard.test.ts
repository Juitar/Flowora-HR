import { describe, expect, it } from 'vitest'
import { normalizeChineseResidentIdCard } from './identityCard'

describe('normalizeChineseResidentIdCard', () => {
  it('accepts a valid 18-digit card and normalizes lowercase x', () => {
    expect(normalizeChineseResidentIdCard('11010519491231002x')).toBe('11010519491231002X')
  })

  it('rejects an invalid checksum, date, or length', () => {
    expect(normalizeChineseResidentIdCard('110105194912310021')).toBeUndefined()
    expect(normalizeChineseResidentIdCard('11010519490231002X')).toBeUndefined()
    expect(normalizeChineseResidentIdCard('11010519491231002')).toBeUndefined()
  })
})
