import { describe, expect, it } from 'vitest'
import { createAiSendGate } from './sendGate'

describe('createAiSendGate', () => {
  it('rejects a second send until the active request releases the gate', () => {
    const gate = createAiSendGate()

    expect(gate.tryAcquire()).toBe(true)
    expect(gate.tryAcquire()).toBe(false)
    gate.release()
    expect(gate.tryAcquire()).toBe(true)
  })
})
