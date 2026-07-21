import { describe, expect, it } from 'vitest'
import { advanceAiStream, terminalState } from './streamMachine'

describe('AI stream state machine', () => {
  it('does not advance on duplicates and reconnects on gaps', () => {
    const current = { state: 'streaming' as const, lastSequence: 2, lastEventId: 'r:2' }
    expect(advanceAiStream(current, { sequence: 2, requestId: 'r' }, 'content.delta')).toBe(current)
    expect(advanceAiStream(current, { sequence: 4, requestId: 'r' }, 'content.delta').state).toBe('reconnecting')
  })

  it('maps backend terminal states without treating accepted cancellation as terminal', () => {
    expect(terminalState('PARTIAL_SUCCESS')).toBe('partial')
    expect(terminalState('CANCELLED')).toBe('cancelled')
    expect(terminalState('FAILED')).toBe('failed')
  })
})
