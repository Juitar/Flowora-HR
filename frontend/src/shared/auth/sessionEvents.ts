const channel = typeof BroadcastChannel === 'undefined' ? null : new BroadcastChannel('flowora-auth')

export function broadcastLogout(): void {
  channel?.postMessage('logout')
}

export function onRemoteLogout(listener: () => void): () => void {
  if (!channel) return () => undefined
  const handler = (event: MessageEvent) => { if (event.data === 'logout') listener() }
  channel.addEventListener('message', handler)
  return () => channel.removeEventListener('message', handler)
}
