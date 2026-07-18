import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useAiAssistantStore } from './store'

describe('AI assistant store', () => {
  beforeEach(() => useAiAssistantStore.getState().reset())

  it('detaches the local stream on close without discarding its recovery cursor', () => {
    const abort = { abort: vi.fn() } as unknown as AbortController
    useAiAssistantStore.getState().setStream({ assistantMessageId: 'm1', streamState: 'streaming', lastSequence: 4, lastEventId: 'r:4', streamAbort: abort })
    useAiAssistantStore.getState().closePanel()
    expect(abort.abort).toHaveBeenCalledOnce()
    expect(useAiAssistantStore.getState()).toMatchObject({ panelOpen: false, assistantMessageId: 'm1', streamState: 'reconnecting', lastSequence: 4 })
  })

  it('clears sessions drafts context and stream state on logout reset', () => {
    useAiAssistantStore.setState({ activeSessionId: 's1', assistantMessageId: 'm1', drafts: [{ id: 'd1' } as never] })
    useAiAssistantStore.getState().reset()
    expect(useAiAssistantStore.getState()).toMatchObject({ activeSessionId: null, assistantMessageId: null, drafts: [], pageContext: null, streamState: 'idle' })
  })

  it('releases the active message whenever the stream reaches a terminal state', () => {
    const abort = {} as AbortController
    useAiAssistantStore.getState().setStream({ assistantMessageId: 'm1', streamState: 'streaming', streamAbort: abort })

    useAiAssistantStore.getState().setStream({ streamState: 'failed' })

    expect(useAiAssistantStore.getState()).toMatchObject({ assistantMessageId: null, streamAbort: null, streamState: 'failed' })
  })
})
