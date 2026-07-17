import { describe, expect, it, vi } from 'vitest'
import { createPrefillConsumeSingleFlight } from './api'

describe('createPrefillConsumeSingleFlight', () => {
  it('reuses the same one-time prefill request during StrictMode effect replay', async () => {
    const request = vi.fn().mockResolvedValue({ draftId: 'draft-1' })
    const consume = createPrefillConsumeSingleFlight(request)

    const first = consume('token-1')
    const replay = consume('token-1')

    expect(replay).toBe(first)
    await expect(replay).resolves.toEqual({ draftId: 'draft-1' })
    expect(request).toHaveBeenCalledTimes(1)
  })
})
