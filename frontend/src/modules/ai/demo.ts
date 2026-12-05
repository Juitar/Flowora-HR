import type { AiMessage, AiSession, AiStreamEvent } from './api'

const sessions: AiSession[] = []
const messages = new Map<string, AiMessage[]>()
export const demoAi = {
  sessions: () => sessions.filter((s) => s.status !== 'CLOSED'),
  create(title: string): AiSession { const session = { id: crypto.randomUUID(), title, status: 'ACTIVE', version: 1 }; sessions.unshift(session); messages.set(session.id, []); return session },
  update(id: string, title?: string, status?: string): AiSession { const session = sessions.find((s) => s.id === id); if (!session) throw new Error('演示会话不存在'); if (title) session.title = title; if (status) session.status = status; session.version++; return { ...session } },
  messages: (id: string) => messages.get(id) ?? [],
  message: (id: string) => [...messages.values()].flat().find((m) => m.id === id),
  async send(input: { sessionId: string; question: string; signal?: AbortSignal; onEvent: (name: string, event: AiStreamEvent) => void }) {
    const list = messages.get(input.sessionId)
    if (!list) throw new Error('演示会话不存在')
    const answer = /考勤|打卡|请假/.test(input.question) ? '演示数据：本月计划出勤 22 天，已出勤 20 天，年假剩余 64 小时。你可以在个人中心查看考勤详情。' : /审批|待办/.test(input.question) ? '演示数据：当前没有待处理审批。可以前往审批中心查看申请记录。' : /组织|员工|部门/.test(input.question) ? '演示数据：产品研发部展示了两位示例员工，可以在组织与成员中查看。' : '你好，我是 Flora 的本地演示助手。你可以问我关于考勤、待办或组织的问题；回答使用示例数据。'
    const id = crypto.randomUUID()
    list.push({ id: crypto.randomUUID(), role: 'USER', contentSummary: input.question, status: 'SUCCESS' })
    const reply: AiMessage = { id, role: 'ASSISTANT', contentSummary: answer, status: 'SUCCESS', lastSequence: 2 }
    list.push(reply)
    const emit = (name: string, sequence: number, extra: Partial<AiStreamEvent> = {}) => input.onEvent(name, { messageId: id, sessionId: input.sessionId, sequence, status: sequence === 2 ? 'SUCCESS' : 'STREAMING', ...extra })
    if (input.signal?.aborted) throw new DOMException('已取消', 'AbortError')
    emit('message.start', 0)
    emit('content.delta', 1, { delta: answer, deltaType: 'ANSWER' })
    emit('message.end', 2)
  },
}
