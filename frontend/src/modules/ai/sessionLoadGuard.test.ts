import { describe, expect, it } from 'vitest'
import { createAiSessionLoadGuard } from './sessionLoadGuard'

describe('createAiSessionLoadGuard', () => {
  it('rejects a session list response that began before a new session was created', () => {
    const guard = createAiSessionLoadGuard()
    const staleRequest = guard.begin()

    guard.invalidate()

    expect(guard.isCurrent(staleRequest)).toBe(false)
    expect(guard.isCurrent(guard.begin())).toBe(true)
  })
})
