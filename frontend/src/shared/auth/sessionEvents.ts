const channel = typeof BroadcastChannel === 'undefined' ? null : new BroadcastChannel('flowora-auth')

type SessionEvent =
  | { type: 'logout' }
  | { type: 'activity'; occurredAt: number }

export function broadcastLogout(): void {
  channel?.postMessage({ type: 'logout' } satisfies SessionEvent)
}

export function onRemoteLogout(listener: () => void): () => void {
  if (!channel) return () => undefined
  const handler = (event: MessageEvent<SessionEvent | string>) => {
    if (event.data === 'logout' || (typeof event.data === 'object' && event.data?.type === 'logout')) listener()
  }
  channel.addEventListener('message', handler)
  return () => channel.removeEventListener('message', handler)
}

export function broadcastActivity(occurredAt = Date.now()): void {
  channel?.postMessage({ type: 'activity', occurredAt } satisfies SessionEvent)
}

export function onRemoteActivity(listener: (occurredAt: number) => void): () => void {
  if (!channel) return () => undefined
  const handler = (event: MessageEvent<SessionEvent>) => {
    if (event.data?.type === 'activity' && Number.isFinite(event.data.occurredAt)) {
      listener(event.data.occurredAt)
    }
  }
  channel.addEventListener('message', handler)
  return () => channel.removeEventListener('message', handler)
}
