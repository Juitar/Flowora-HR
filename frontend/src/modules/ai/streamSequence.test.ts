import { describe, expect, it } from 'vitest'
import { acceptAiSequence } from './streamSequence'

describe('acceptAiSequence', () => {
  it('accepts the first and next event', () => {
    expect(acceptAiSequence(-1, 0)).toBe('accept')
    expect(acceptAiSequence(0, 1)).toBe('accept')
  })

  it('rejects duplicate and detects a gap', () => {
    expect(acceptAiSequence(2, 2)).toBe('duplicate')
    expect(acceptAiSequence(2, 4)).toBe('gap')
  })
})
