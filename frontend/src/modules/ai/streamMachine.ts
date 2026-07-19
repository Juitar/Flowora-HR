import { acceptAiSequence } from './streamSequence'
import type { AiStreamState } from './store'

export type AiStreamCursor = { state: AiStreamState; lastSequence: number; lastEventId: string | null }

export function advanceAiStream(cursor: AiStreamCursor, incoming: { sequence: number; requestId?: string }, eventName: string): AiStreamCursor {
  const decision = acceptAiSequence(cursor.lastSequence, incoming.sequence)
  if (decision === 'duplicate') return cursor
  if (decision === 'gap') return { ...cursor, state: 'reconnecting' }
  const state: AiStreamState = eventName === 'message.end' ? terminalState('success') : eventName === 'error' ? 'failed' : 'streaming'
  return { state, lastSequence: incoming.sequence, lastEventId: `${incoming.requestId ?? 'stream'}:${incoming.sequence}` }
}

export function terminalState(status?: string): AiStreamState {
  if (status === 'PARTIAL_SUCCESS') return 'partial'
  if (status === 'CANCELLED') return 'cancelled'
  if (status === 'FAILED' || status === 'BLOCKED') return 'failed'
  return 'idle'
}
