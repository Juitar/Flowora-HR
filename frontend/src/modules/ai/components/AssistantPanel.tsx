import { CloseOutlined, FileTextOutlined, PlusOutlined, StopOutlined } from '@ant-design/icons'
import { Alert, Button, Collapse, Input, List, Skeleton, Space } from 'antd'
import { useCallback, useEffect, useRef, useState } from 'react'
import { useLocation } from 'react-router-dom'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { FloraAgent, type FloraState } from '../../../shared/components/FloraAgent'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import { aiApi, streamAiMessage, type AiMessage, type AiSession } from '../api'

type RenderMessage = { id: string; role: 'USER' | 'ASSISTANT'; content: string; thinking?: string; status: string; errorCode?: string }

export function AssistantPanel({ open, onClose, onStateChange }: { open: boolean; onClose: () => void; onStateChange: (state: FloraState) => void }) {
  const location = useLocation()
  const [sessions, setSessions] = useState<AiSession[]>([])
  const [activeSession, setActiveSession] = useState<AiSession | null>(null)
  const [messages, setMessages] = useState<RenderMessage[]>([])
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [assistantId, setAssistantId] = useState<string | null>(null)
  const [lastQuestion, setLastQuestion] = useState<string | null>(null)
  const [historyOpen, setHistoryOpen] = useState(false)
  const skipMessageLoadFor = useRef<string | null>(null)

  const loadSessions = useCallback(async () => {
    setLoading(true); setError(null)
    try { const next = await aiApi.sessions(); setSessions(next); setActiveSession((current) => current ? next.find((item) => item.id === current.id) ?? null : null) }
    catch (error) { setError(error instanceof Error ? error.message : 'AI 会话加载失败') } finally { setLoading(false) }
  }, [])
  useEffect(() => { if (open) void loadSessions() }, [loadSessions, open])
  useEffect(() => {
    if (!activeSession) { setMessages([]); return }
    if (skipMessageLoadFor.current === activeSession.id) { skipMessageLoadFor.current = null; return }
    let cancelled = false
    void aiApi.messages(activeSession.id).then((items) => { if (!cancelled) setMessages(items.map(toRenderMessage)) }).catch((error) => { if (!cancelled) setError(error instanceof Error ? error.message : '消息加载失败') })
    return () => { cancelled = true }
  }, [activeSession])

  const createSession = async (): Promise<AiSession | undefined> => {
    try { const created = await aiApi.createSession('新会话', location.pathname); skipMessageLoadFor.current = created.id; setSessions((current) => [created, ...current]); setActiveSession(created); setMessages([]); return created }
    catch (error) { setError(error instanceof Error ? error.message : '创建会话失败'); return undefined }
  }
  const send = async (question = input.trim()) => {
    if (!question || assistantId) return
    let session: AiSession | undefined = activeSession ?? undefined
    if (!session) { session = await createSession(); if (!session) return }
    if (isPlaceholderTitle(session.title)) {
      try {
        const renamed = await aiApi.updateSession(session.id, question.replace(/\s+/g, ' ').trim().slice(0, 24), session.version)
        session = renamed
        setSessions((current) => current.map((item) => item.id === renamed.id ? renamed : item))
      } catch (error) {
        // A title update conflict must not prevent the user's question from being sent.
        setError(error instanceof Error ? `会话标题未更新：${error.message}` : '会话标题未更新')
      }
    }
    setInput(''); setError(null); setLastQuestion(question); onStateChange('thinking')
    setMessages((current) => [...current, { id: crypto.randomUUID(), role: 'USER', content: question, status: 'SUCCESS' }])
    try {
      await streamAiMessage({ sessionId: session.id, question, route: location.pathname, onEvent: (name, event) => {
        if (name === 'message.start') { setAssistantId(event.messageId); setMessages((current) => [...current, { id: event.messageId, role: 'ASSISTANT', content: '', status: 'STREAMING' }]); return }
        if (name === 'content.delta') setMessages((current) => current.map((item) => item.id === event.messageId ? event.deltaType === 'THINKING' ? { ...item, thinking: (item.thinking ?? '') + (event.delta ?? '') } : { ...item, content: item.content + (event.delta ?? '') } : item))
        if (name === 'message.end') { setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, status: event.status } : item)); setAssistantId(null); onStateChange(event.status === 'SUCCESS' ? 'happy' : 'concerned') }
        if (name === 'error') { setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, status: 'FAILED', errorCode: event.errorCode } : item)); setAssistantId(null); setError(event.errorCode || 'AI 回复失败'); onStateChange('concerned') }
      } })
    } catch (error) { setError(error instanceof Error ? error.message : 'AI 请求失败'); setAssistantId(null); onStateChange('concerned') }
  }
  const cancel = async () => { if (!assistantId) return; try { await aiApi.cancel(assistantId) } catch (error) { setError(error instanceof Error ? error.message : '停止生成失败') } }
  const selectSession = (session: AiSession) => { setActiveSession(session); setHistoryOpen(false) }
  const sessionItems = (items: AiSession[]) => <List size="small" split={false} dataSource={items} renderItem={(item) => <List.Item className={`flora-session-item ${item.id === activeSession?.id ? 'flora-session-active' : ''}`} role="button" tabIndex={0} aria-current={item.id === activeSession?.id ? 'page' : undefined} onClick={() => selectSession(item)} onKeyDown={(event) => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); selectSession(item) } }}>{item.title || '未命名会话'}</List.Item>} />

  return <aside className={`flora-sliding-panel ${open ? 'open' : ''}`} aria-hidden={!open}>
    <div className="flora-panel-header"><div className="flora-panel-title"><FloraAgent state={assistantId ? 'thinking' : 'listening'} size={28} /><h3>Flora 智能助手</h3></div><Button type="text" icon={<CloseOutlined />} aria-label="关闭智能助手" onClick={onClose} /></div>
    <div className="flora-session-bar"><Button icon={<PlusOutlined />} onClick={() => void createSession()}>新会话</Button><Button type="text" icon={<FileTextOutlined />} aria-label="草稿入口" disabled>草稿</Button></div>
    <div className="flora-session-list">{loading ? <Skeleton active paragraph={{ rows: 2 }} /> : sessions.length ? <><div className="flora-session-heading"><span>最近会话</span>{sessions.length > 3 && <Button type="link" size="small" aria-expanded={historyOpen} aria-controls="flora-history-drawer" onClick={() => setHistoryOpen(true)}>查看全部</Button>}</div>{sessionItems(sessions.slice(0, 3))}</> : <FloworaEmptyState title="暂无会话" />}
      {historyOpen && <div id="flora-history-drawer" className="flora-history-drawer" role="dialog" aria-label="全部会话">
        <div className="flora-history-drawer-header"><strong>全部会话</strong><Button type="text" icon={<CloseOutlined />} aria-label="关闭全部会话" onClick={() => setHistoryOpen(false)} /></div>
        <div className="flora-history-drawer-list">{sessionItems(sessions)}</div>
      </div>}
    </div>
    <div className="flora-panel-body">{error && <Alert type="error" showIcon message={error} action={lastQuestion ? <Button size="small" onClick={() => void send(lastQuestion)}>重新生成</Button> : undefined} />}{messages.map((item) => <div key={item.id} className={`flora-msg-bubble ${item.role === 'USER' ? 'user' : 'bot'}`}>{item.role === 'ASSISTANT' && item.thinking && <Collapse ghost size="small" items={[{ key: 'thinking', label: item.content ? '思考过程' : '正在思考', children: <div>{item.thinking}</div> }]} />}{item.role === 'ASSISTANT' && item.content ? <div className="flora-markdown"><ReactMarkdown remarkPlugins={[remarkGfm]} components={{ a: ({ href, children }) => <a href={href} target="_blank" rel="noopener noreferrer">{children}</a> }}>{item.content}</ReactMarkdown></div> : messageContent(item)}</div>)}</div>
    <div className="flora-panel-footer"><Space.Compact block><Input value={input} onChange={(event) => setInput(event.target.value)} onPressEnter={() => void send()} disabled={Boolean(assistantId)} placeholder="输入你的问题" /><Button type="primary" disabled={!input.trim() || Boolean(assistantId)} onClick={() => void send()}>发送</Button>{assistantId && <Button danger icon={<StopOutlined />} aria-label="停止生成" onClick={() => void cancel()} />}</Space.Compact></div>
  </aside>
}

function toRenderMessage(item: AiMessage): RenderMessage { return { id: item.id, role: item.role === 'USER' ? 'USER' : 'ASSISTANT', content: item.contentSummary, status: item.status, errorCode: item.errorCode } }

function messageContent(item: RenderMessage): string {
  if (item.content) return item.content
  if (item.status === 'STREAMING') return item.thinking ? '' : '正在生成...'
  if (item.status === 'CANCELLED') return '已停止生成'
  if (item.status === 'FAILED') return item.errorCode ? `生成失败：${item.errorCode}` : '生成失败'
  return '暂无内容'
}

function isPlaceholderTitle(title: string): boolean {
  return title === '新会话' || title === '新对话'
}
