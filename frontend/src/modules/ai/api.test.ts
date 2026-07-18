import { describe, expect, it, vi } from 'vitest'
import { consumeAiStream, createPrefillConsumeSingleFlight } from './api'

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

  it('consumes a CRLF terminal event even when the stream has no trailing blank line', async () => {
    const onEvent = vi.fn()
    const body = new ReadableStream<Uint8Array>({
      start(controller) {
        controller.enqueue(new TextEncoder().encode('event: message.end\r\ndata: {"messageId":"12345678901234567","sequence":2,"status":"PARTIAL_SUCCESS"}'))
        controller.close()
      },
    })

    await consumeAiStream(new Response(body), onEvent)

    expect(onEvent).toHaveBeenCalledWith('message.end', expect.objectContaining({ messageId: '12345678901234567', sequence: 2, status: 'PARTIAL_SUCCESS' }))
  })
})
