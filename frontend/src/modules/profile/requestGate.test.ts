import { describe, expect, it } from 'vitest'
import { createRequestGate } from './requestGate'

describe('createRequestGate', () => {
  it('rejects an earlier response after a newer request starts', () => {
    const gate = createRequestGate()
    const first = gate.next()
    const second = gate.next()
    expect(gate.isCurrent(first)).toBe(false)
    expect(gate.isCurrent(second)).toBe(true)
  })
})
