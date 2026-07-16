import { httpClient } from '../../shared/http/client'
import { tokenStorage } from '../../shared/auth/tokenStorage'
import type { Result } from '../../shared/types/api'

export type AiSession = { id: string; title: string; status: string; version: number; lastMessageTime?: string }
export type AiMessage = { id: string; role: 'USER' | 'ASSISTANT' | string; contentSummary: string; status: string; errorCode?: string }
export type AiStreamEvent = { messageId: string; userMessageId?: string; sessionId?: string; sequence: number; status: string; delta?: string; errorCode?: string }

export const aiApi = {
  async sessions(): Promise<AiSession[]> { const response = await httpClient.get<Result<AiSession[]>>('/v1/ai/sessions'); return response.data.data },
  async createSession(title: string, route: string): Promise<AiSession> { const response = await httpClient.post<Result<AiSession>>('/v1/ai/sessions', { title, route }, { headers: { 'X-Request-Id': crypto.randomUUID() } }); return response.data.data },
  async messages(id: string): Promise<AiMessage[]> { const response = await httpClient.get<Result<AiMessage[]>>(`/v1/ai/sessions/${id}/messages`); return response.data.data },
  async cancel(id: string): Promise<void> { await httpClient.post<Result<null>>(`/v1/ai/messages/${id}/cancel`) },
}

export async function streamAiMessage(input: { sessionId: string; question: string; route: string; onEvent: (name: string, event: AiStreamEvent) => void }): Promise<void> {
  const token = tokenStorage.get()
  const response = await fetch(`/api/v1/ai/sessions/${input.sessionId}/messages/stream`, {
    method: 'POST', credentials: 'include', headers: { 'Content-Type': 'application/json', 'X-Request-Id': crypto.randomUUID(), ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: JSON.stringify({ clientMessageId: crypto.randomUUID(), question: input.question, route: input.route }),
  })
  if (!response.ok || !response.body) {
    const failure = await response.json().catch(() => undefined) as Result<unknown> | undefined
    throw new Error(failure?.message || `AI 请求失败（${response.status}）`)
  }
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    let boundary = buffer.indexOf('\n\n')
    while (boundary >= 0) {
      const block = buffer.slice(0, boundary)
      buffer = buffer.slice(boundary + 2)
      const name = block.match(/^event:\s*(.+)$/m)?.[1]
      const data = block.match(/^data:\s*(.+)$/m)?.[1]
      if (name && data) input.onEvent(name, JSON.parse(data) as AiStreamEvent)
      boundary = buffer.indexOf('\n\n')
    }
  }
}
