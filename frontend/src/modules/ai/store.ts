import { create } from 'zustand'
import type { AiDraft, AiPageContext } from './api'

export type AiStreamState = 'idle' | 'connecting' | 'streaming' | 'reconnecting' | 'partial' | 'cancelled' | 'failed'

type AiAssistantState = {
  panelOpen: boolean
  activeSessionId: string | null
  assistantMessageId: string | null
  streamState: AiStreamState
  lastEventId: string | null
  lastSequence: number
  drafts: AiDraft[]
  pageContext: AiPageContext | null
  streamAbort: AbortController | null
  openPanel: () => void
  closePanel: () => void
  setActiveSessionId: (id: string | null) => void
  setStream: (value: Partial<Pick<AiAssistantState, 'assistantMessageId' | 'streamState' | 'lastEventId' | 'lastSequence' | 'streamAbort'>>) => void
  setDrafts: (drafts: AiDraft[]) => void
  setPageContext: (context: AiPageContext) => void
  clearStream: (state?: AiStreamState) => void
  reset: () => void
}

const initial = {
  panelOpen: false,
  activeSessionId: null,
  assistantMessageId: null,
  streamState: 'idle' as AiStreamState,
  lastEventId: null,
  lastSequence: -1,
  drafts: [] as AiDraft[],
  pageContext: null as AiPageContext | null,
  streamAbort: null as AbortController | null,
}

export const useAiAssistantStore = create<AiAssistantState>((set, get) => ({
  ...initial,
  openPanel: () => set({ panelOpen: true }),
  closePanel: () => {
    const state = get()
    state.streamAbort?.abort()
    set({ panelOpen: false, streamAbort: null, streamState: state.assistantMessageId ? 'reconnecting' : state.streamState })
  },
  setActiveSessionId: (activeSessionId) => set({ activeSessionId }),
  setStream: (value) => set((state) => {
    const nextState = value.streamState ?? state.streamState
    if (['idle', 'partial', 'cancelled', 'failed'].includes(nextState)) {
      return { ...value, assistantMessageId: null, streamAbort: null }
    }
    return value
  }),
  setDrafts: (drafts) => set({ drafts }),
  setPageContext: (pageContext) => {
    const state = get()
    if (state.pageContext?.route !== pageContext.route) {
      state.streamAbort?.abort()
      set({ pageContext, streamAbort: null, streamState: state.assistantMessageId ? 'reconnecting' : 'idle' })
      return
    }
    set({ pageContext })
  },
  clearStream: (streamState = 'idle') => {
    get().streamAbort?.abort()
    set({ assistantMessageId: null, streamState, lastEventId: null, lastSequence: -1, streamAbort: null })
  },
  reset: () => {
    get().streamAbort?.abort()
    set({ ...initial })
  },
}))

export function resetAiAssistantState(): void {
  useAiAssistantStore.getState().reset()
}
