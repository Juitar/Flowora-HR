import { httpClient } from '../../shared/http/client'
import { tokenStorage } from '../../shared/auth/tokenStorage'
import type { Result } from '../../shared/types/api'

export type AiSession = { id: string; title: string; status: string; version: number; lastMessageTime?: string }
export type AiMessage = { id: string; requestId?: string; role: 'USER' | 'ASSISTANT' | string; contentSummary: string; intentType?: string; status: string; lastSequence?: number; evidence?: string; warnings?: string; errorCode?: string }
export type AiToolDefinition = { code: string; version: string; description: string; riskLevel: string; requiredAuthority: string; timeoutMs: number; maxResults: number }
export type AiNavigationSuggestion = { type: 'NAVIGATE'; route: string; label?: string; text?: string }
export type AiPageSuggestion = { type: 'ASK' | 'DRAFT' | 'NAVIGATE'; text: string; route: string; requiredPermission: string }
export type AiCapabilities = { route: string; tools: AiToolDefinition[]; availableActions: string[]; suggestedQuestions: AiPageSuggestion[]; navigationSuggestions: AiNavigationSuggestion[]; contextVersion: number }
export type AiDraft = { id: string; sessionId: string; messageId: string; actionType: string; targetModule: string; businessPayload: string; riskLevel: string; status: string; expireTime: string; version: number }
export type AiDraftAdoption = { redirectRoute: string; prefillToken: string; expiresAt: string }
export type AiDraftPrefill = { draftId: string; actionType: 'PROFILE_EDIT' | 'LEAVE_DRAFT' | 'OVERTIME_DRAFT' | 'REPAIR_DRAFT' | string; targetModule: string; redirectRoute: string; payload: Record<string, unknown>; expiresAt: string }
export type AiTodoItem = { id: string; type: string; title: string; route: string; dueTime?: string; sourceModule: string }
export type AiTodos = { items?: AiTodoItem[]; total?: number; partial?: boolean; approvals?: unknown[]; attendance?: Record<string, unknown>; payslips?: unknown[]; warnings?: string[]; evidence?: string[]; generatedAt?: string }
export type AiPageContext = { route: string; module?: string; pageName?: string; entity?: Record<string, unknown>; selection?: Record<string, unknown>; uiState?: Record<string, unknown>; contextVersion: number }
export type AiStreamEvent = { messageId: string; userMessageId?: string; sessionId?: string; requestId?: string; sequence: number; status: string; delta?: string; deltaType?: 'THINKING' | 'ANSWER'; errorCode?: string; evidence?: unknown; action?: unknown; warnings?: unknown }
export type AiCallLog = { id: string; requestId: string; userId?: string; sessionId?: string; messageId?: string; pageRoute?: string; intentType?: string; toolCode?: string; permissionResult?: string; modelName?: string; tokens?: number; latencyMs?: number; status: string; resultSummary?: string; createTime: string }
export type PageResult<T> = { total: number; page: number; pageSize: number; records: T[] }

const aiIdFields = '(?:id|sessionId|messageId|userMessageId|parentMessageId|draftId)'

function parseAiJson<T>(raw: string): T {
  // Spring serializes Long IDs as JSON numbers. Preserve snowflake IDs before JSON.parse rounds them.
  const lossless = raw.replace(new RegExp(`"(${aiIdFields})"\\s*:\\s*(-?\\d{16,})`, 'g'), '"$1":"$2"')
  return JSON.parse(lossless) as T
}

function transformAiResponse(data: unknown): unknown {
  return typeof data === 'string' && data ? parseAiJson(data) : data
}

const aiResponseConfig = { transformResponse: [transformAiResponse] }
const writeConfig = () => ({ ...aiResponseConfig, headers: { 'X-Request-Id': crypto.randomUUID() } })

export function createPrefillConsumeSingleFlight<T>(request: (prefillToken: string) => Promise<T>) {
  const requests = new Map<string, Promise<T>>()
  return (prefillToken: string): Promise<T> => {
    const existing = requests.get(prefillToken)
    if (existing) return existing
    const pending = request(prefillToken)
    requests.set(prefillToken, pending)
    void pending.catch(() => requests.delete(prefillToken))
    return pending
  }
}

const consumePrefillOnce = createPrefillConsumeSingleFlight((prefillToken: string) => httpClient
  .post<Result<AiDraftPrefill>>('/v1/ai/action-drafts/prefill/consume', { prefillToken }, writeConfig())
  .then((response) => response.data.data))

export const aiApi = {
  async capabilities(context: AiPageContext): Promise<AiCapabilities> { const response = await httpClient.get<Result<AiCapabilities>>('/v1/ai/capabilities', { ...aiResponseConfig, params: { route: context.route, module: context.module } }); return response.data.data },
  async sessions(): Promise<AiSession[]> { const response = await httpClient.get<Result<PageResult<AiSession>>>('/v1/ai/sessions', { ...aiResponseConfig, params: { page: 1, size: 50 } }); return response.data.data.records },
  async createSession(title: string, route: string): Promise<AiSession> { const response = await httpClient.post<Result<AiSession>>('/v1/ai/sessions', { title, route }, { ...aiResponseConfig, headers: { 'X-Request-Id': crypto.randomUUID() } }); return response.data.data },
  async updateSession(id: string, title: string | undefined, version: number, status?: 'ACTIVE' | 'CLOSED'): Promise<AiSession> { const response = await httpClient.patch<Result<AiSession>>(`/v1/ai/sessions/${id}`, { title, version, status }, writeConfig()); return response.data.data },
  async messages(id: string): Promise<AiMessage[]> { const response = await httpClient.get<Result<PageResult<AiMessage>>>(`/v1/ai/sessions/${id}/messages`, { ...aiResponseConfig, params: { page: 1, size: 100 } }); return response.data.data.records },
  async message(id: string): Promise<AiMessage> { const response = await httpClient.get<Result<AiMessage>>(`/v1/ai/messages/${id}`, aiResponseConfig); return response.data.data },
  async cancel(id: string): Promise<void> { await httpClient.post<Result<null>>(`/v1/ai/messages/${id}/cancel`, undefined, writeConfig()) },
  async feedback(id: string, feedbackType: 'HELPFUL' | 'NOT_HELPFUL' | 'REPORTED', reasonCode?: string, comment?: string): Promise<void> { await httpClient.post<Result<null>>(`/v1/ai/messages/${id}/feedback`, { feedbackType, reasonCode, comment }, writeConfig()) },
  async todos(): Promise<AiTodos> { const response = await httpClient.post<Result<AiTodos>>('/v1/ai/todos'); return response.data.data },
  async pageSuggestions(context: AiPageContext): Promise<{ route: string; contextVersion: number; suggestions: AiPageSuggestion[] }> { const response = await httpClient.post<Result<{ route: string; contextVersion: number; suggestions: AiPageSuggestion[] }>>('/v1/ai/page-suggestions', { route: context.route, context }); return response.data.data },
  async drafts(): Promise<AiDraft[]> { const response = await httpClient.get<Result<PageResult<AiDraft>>>('/v1/ai/action-drafts', { ...aiResponseConfig, params: { page: 1, size: 50 } }); return response.data.data.records },
  async adoptDraft(id: string, version: number): Promise<AiDraftAdoption> { const response = await httpClient.post<Result<AiDraftAdoption>>(`/v1/ai/action-drafts/${id}/adopt`, { version }, writeConfig()); return response.data.data },
  consumePrefill(prefillToken: string): Promise<AiDraftPrefill> { return consumePrefillOnce(prefillToken) },
  async cancelDraft(id: string, version: number): Promise<void> { await httpClient.post<Result<null>>(`/v1/ai/action-drafts/${id}/cancel`, { version }, writeConfig()) },
  async callLogs(params: Record<string, unknown>): Promise<PageResult<AiCallLog>> { const response = await httpClient.get<Result<PageResult<AiCallLog>>>('/v1/ai/admin/call-logs', { ...aiResponseConfig, params }); return response.data.data },
}

export async function streamAiMessage(input: { sessionId: string; question: string; context: AiPageContext; requestId?: string; clientMessageId?: string; signal?: AbortSignal; onEvent: (name: string, event: AiStreamEvent) => void }): Promise<void> {
  if (import.meta.env.DEV && import.meta.env.MODE === 'demo') return (await import('./demo')).demoAi.send(input)
  const token = tokenStorage.get()
  const requestId = input.requestId ?? crypto.randomUUID()
  const clientMessageId = input.clientMessageId ?? crypto.randomUUID()
  const response = await fetch(`/api/v1/ai/sessions/${input.sessionId}/messages/stream`, {
    method: 'POST', credentials: 'include', signal: input.signal, headers: { 'Content-Type': 'application/json', 'X-Request-Id': requestId, ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: JSON.stringify({ clientMessageId, question: input.question, content: input.question, route: input.context.route, context: input.context, mode: 'ANSWER' }),
  })
  await consumeAiStream(response, input.onEvent)
}

export async function reconnectAiMessage(input: { messageId: string; afterSequence: number; requestId?: string; signal?: AbortSignal; onEvent: (name: string, event: AiStreamEvent) => void }): Promise<void> {
  const token = tokenStorage.get()
  const response = await fetch(`/api/v1/ai/messages/${input.messageId}/stream/reconnect?afterSequence=${input.afterSequence}`, {
    method: 'POST', credentials: 'include', signal: input.signal, headers: { 'Last-Event-ID': `${input.requestId ?? 'recover'}:${input.afterSequence}`, ...(token ? { Authorization: `Bearer ${token}` } : {}) },
  })
  await consumeAiStream(response, input.onEvent)
}

export async function consumeAiStream(response: Response, onEvent: (name: string, event: AiStreamEvent) => void): Promise<void> {
  if (!response.ok || !response.body) {
    const failure = await response.json().catch(() => undefined) as Result<unknown> | undefined
    throw new Error(failure?.message || `AI 请求失败（${response.status}）`)
  }
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  const consumeBlock = (block: string) => {
    const name = block.match(/^event:\s*(.+)$/m)?.[1]
    const data = block.match(/^data:\s*(.+)$/m)?.[1]
    if (name && data) onEvent(name.trim(), parseAiJson<AiStreamEvent>(data.trim()))
  }
  const drain = (final: boolean) => {
    buffer = buffer.replace(/\r\n/g, '\n')
    let boundary = buffer.indexOf('\n\n')
    while (boundary >= 0) {
      consumeBlock(buffer.slice(0, boundary))
      buffer = buffer.slice(boundary + 2)
      boundary = buffer.indexOf('\n\n')
    }
    if (final && buffer.trim()) {
      consumeBlock(buffer)
      buffer = ''
    }
  }
  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    drain(false)
  }
  buffer += decoder.decode()
  drain(true)
}
