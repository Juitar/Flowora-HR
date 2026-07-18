import { CalendarOutlined, CheckOutlined, ClockCircleOutlined, CloseOutlined, DislikeOutlined, FileDoneOutlined, FileTextOutlined, LikeOutlined, PlusOutlined, StopOutlined } from '@ant-design/icons'
import { Alert, Button, Collapse, Empty, Input, List, Skeleton, Space, Tag, Tooltip, message } from 'antd'
import { useCallback, useEffect, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { FloraAgent, type FloraState } from '../../../shared/components/FloraAgent'
import emptyNoRecords from '../../../assets/illustrations/empties/empty-no-records.svg?url'
import { aiApi, reconnectAiMessage, streamAiMessage, type AiCapabilities, type AiDraft, type AiMessage, type AiSession, type AiStreamEvent, type AiTodos } from '../api'
import { createAiSendGate } from '../sendGate'
import { acceptAiSequence } from '../streamSequence'

type RenderMessage = { id: string; role: 'USER' | 'ASSISTANT'; content: string; thinking?: string; status: string; sequence?: number; evidence?: string; warnings?: string; tool?: { toolCode?: string; status?: string }; action?: { type?: string; route?: string; actionType?: string; status?: string; draftId?: string; version?: number }; errorCode?: string; feedback?: string }

export function AssistantPanel({ open, onClose, onStateChange }: { open: boolean; onClose: () => void; onStateChange: (state: FloraState) => void }) {
  const location = useLocation()
  const navigate = useNavigate()
  const [sessions, setSessions] = useState<AiSession[]>([])
  const [activeSession, setActiveSession] = useState<AiSession | null>(null)
  const [messages, setMessages] = useState<RenderMessage[]>([])
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [assistantId, setAssistantId] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [lastQuestion, setLastQuestion] = useState<string | null>(null)
  const [historyOpen, setHistoryOpen] = useState(false)
  const [draftsOpen, setDraftsOpen] = useState(false)
  const [capabilities, setCapabilities] = useState<AiCapabilities | null>(null)
  const [todos, setTodos] = useState<AiTodos | null>(null)
  const [drafts, setDrafts] = useState<AiDraft[]>([])
  const skipMessageLoadFor = useRef<string | null>(null)
  const contextVersion = useRef(0)
  const sendGate = useRef(createAiSendGate())
  const streamGeneration = useRef(0)
  const activeStreamAbort = useRef<AbortController | null>(null)
  const isSending = Boolean(assistantId) || submitting
  const quickActions = [
    { key: 'leave', label: '请假', icon: <CalendarOutlined />, question: '帮我准备请假申请' },
    { key: 'overtime', label: '加班', icon: <ClockCircleOutlined />, question: '帮我准备加班申请' },
    { key: 'repair', label: '补卡', icon: <FileDoneOutlined />, question: '帮我准备补卡申请' },
  ]

  const loadSessions = useCallback(async () => {
    setLoading(true); setError(null)
    try { const next = await aiApi.sessions(); setSessions(next); setActiveSession((current) => current ? next.find((item) => item.id === current.id) ?? null : null) }
    catch (error) { setError(error instanceof Error ? error.message : 'AI 会话加载失败') } finally { setLoading(false) }
  }, [])
  useEffect(() => { if (open) void loadSessions() }, [loadSessions, open])
  useEffect(() => {
    contextVersion.current += 1
    if (!open) return
    const context = { route: location.pathname, module: routeModule(location.pathname), pageName: document.title, uiState: {}, contextVersion: contextVersion.current }
    let cancelled = false
    void aiApi.capabilities(location.pathname).then((value) => { if (!cancelled) setCapabilities(value) }).catch((cause) => { if (!cancelled) setError(readError(cause, '能力发现失败')) })
    void aiApi.pageSuggestions(context).then((value) => { if (!cancelled) setCapabilities((current) => current ? { ...current, suggestedQuestions: value.suggestions } : current) }).catch(() => undefined)
    void aiApi.todos().then((value) => { if (!cancelled) setTodos(value) }).catch(() => { if (!cancelled) setTodos(null) })
    void aiApi.drafts().then((value) => { if (!cancelled) setDrafts(value) }).catch(() => { if (!cancelled) setDrafts([]) })
    return () => { cancelled = true }
  }, [location.pathname, open])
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
  const releaseSend = (generation: number) => {
    if (streamGeneration.current !== generation) return
    sendGate.current.release()
    setSubmitting(false)
  }
  const clearLocalStream = () => {
    streamGeneration.current += 1
    activeStreamAbort.current?.abort()
    activeStreamAbort.current = null
    setAssistantId(null)
    setSubmitting(false)
    sendGate.current.release()
  }
  const startNewSession = async () => {
    const runningMessageId = assistantId
    clearLocalStream()
    setError(null)
    setInput('')
    if (runningMessageId) void aiApi.cancel(runningMessageId).catch(() => undefined)
    await createSession()
  }
  const send = async (question = input.trim()) => {
    if (!question || assistantId || !sendGate.current.tryAcquire()) return
    const generation = ++streamGeneration.current
    const streamAbort = new AbortController()
    activeStreamAbort.current = streamAbort
    let idleTimer: number | undefined
    const refreshIdleTimer = () => {
      if (idleTimer !== undefined) window.clearTimeout(idleTimer)
      idleTimer = window.setTimeout(() => streamAbort.abort(), 45_000)
    }
    refreshIdleTimer()
    setSubmitting(true)
    try {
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
      let streamMessageId: string | null = null
      let streamRequestId: string | undefined
      let lastSequence = -1
      let terminal = false
      const applyEvent = (name: string, event: AiStreamEvent) => {
        if (streamGeneration.current !== generation) return
        refreshIdleTimer()
        const sequenceResult = acceptAiSequence(lastSequence, event.sequence)
        if (sequenceResult === 'duplicate') return
        if (sequenceResult === 'gap') throw new Error('AI 流事件序号不连续')
        lastSequence = event.sequence
        streamMessageId = event.messageId
        streamRequestId = event.requestId
        if (name === 'message.start') { setAssistantId(event.messageId); setMessages((current) => current.some((item) => item.id === event.messageId) ? current : [...current, { id: event.messageId, role: 'ASSISTANT', content: '', status: 'STREAMING', sequence: event.sequence }]); return }
        if (name === 'content.delta') setMessages((current) => current.map((item) => item.id === event.messageId ? event.deltaType === 'THINKING' ? { ...item, thinking: (item.thinking ?? '') + (event.delta ?? ''), sequence: event.sequence } : { ...item, content: item.content + (event.delta ?? ''), sequence: event.sequence } : item))
        if (name === 'tool.start' || name === 'tool.end') setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, tool: asTool(event.action), sequence: event.sequence } : item))
        if (name === 'evidence') setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, evidence: JSON.stringify(event.evidence), sequence: event.sequence } : item))
        if (name === 'action') {
          const action = asAction(event.action)
          setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, action, sequence: event.sequence } : item))
          if (action?.type === 'DRAFT') {
            void aiApi.drafts().then(setDrafts).catch(() => undefined)
            setDraftsOpen(true)
          }
        }
        if (name === 'message.end') { terminal = true; setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, status: event.status, sequence: event.sequence, warnings: event.warnings ? JSON.stringify(event.warnings) : item.warnings } : item)); void aiApi.drafts().then(setDrafts).catch(() => undefined); setAssistantId(null); onStateChange(event.status === 'SUCCESS' ? 'happy' : 'concerned') }
        if (name === 'error') { terminal = true; setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, status: 'FAILED', errorCode: event.errorCode, sequence: event.sequence } : item)); setAssistantId(null); setError(aiErrorText(event.errorCode)); onStateChange('concerned') }
      }
      const recover = async () => {
        if (!streamMessageId) return false
        try { await reconnectAiMessage({ messageId: streamMessageId, afterSequence: Math.max(lastSequence, 0), requestId: streamRequestId, signal: streamAbort.signal, onEvent: applyEvent }); return terminal }
        catch {
          const stored = await aiApi.message(streamMessageId)
          setMessages((current) => current.map((item) => item.id === stored.id ? toRenderMessage(stored) : item))
          terminal = true; setAssistantId(null)
          return true
        }
      }
      try {
        await streamAiMessage({ sessionId: session.id, question, context: { route: location.pathname, module: routeModule(location.pathname), pageName: document.title, uiState: {}, contextVersion: contextVersion.current }, signal: streamAbort.signal, onEvent: applyEvent })
        if (!terminal && !(await recover())) throw new Error('AI 流提前结束')
      } catch (cause) {
        if (streamGeneration.current !== generation) return
        if (streamAbort.signal.aborted) {
          setError('AI 流连接超时，已解除发送锁。你可以新建会话或重新发送。')
          setAssistantId(null)
          onStateChange('concerned')
          return
        }
        try { if (!terminal && await recover()) return } catch { /* handled below */ }
        setError(readError(cause, 'AI 请求失败')); setAssistantId(null); onStateChange('concerned')
      }
    } finally {
      if (idleTimer !== undefined) window.clearTimeout(idleTimer)
      if (activeStreamAbort.current === streamAbort) activeStreamAbort.current = null
      releaseSend(generation)
    }
  }
  const cancel = async () => {
    if (!assistantId) return
    const messageId = assistantId
    try {
      await aiApi.cancel(messageId)
      clearLocalStream()
      setMessages((current) => current.map((item) => item.id === messageId ? { ...item, status: 'CANCELLED' } : item))
      onStateChange('listening')
    } catch (error) { setError(error instanceof Error ? error.message : '停止生成失败') }
  }
  const submitFeedback = async (id: string, type: 'HELPFUL' | 'NOT_HELPFUL') => { try { await aiApi.feedback(id, type); setMessages((current) => current.map((item) => item.id === id ? { ...item, feedback: type } : item)); message.success('感谢你的反馈') } catch (cause) { setError(readError(cause, '反馈提交失败')) } }
  const adoptDraft = async (draft: AiDraft) => { try { const adopted = await aiApi.adoptDraft(draft.id, draft.version); if (!isAllowedRoute(adopted.redirectRoute)) throw new Error('AI 返回了未授权的跳转地址'); clearLocalStream(); setDrafts((current) => current.map((item) => item.id === draft.id ? { ...item, status: 'ADOPTED', version: item.version + 1 } : item)); setDraftsOpen(false); navigate(adopted.redirectRoute, { state: { aiPrefillToken: adopted.prefillToken, aiPrefillExpiresAt: adopted.expiresAt } }) } catch (cause) { setError(readError(cause, '草稿采用失败')) } }
  const adoptDraftFromAction = async (draftId?: string) => {
    const draft = drafts.find((item) => item.id === draftId)
    if (!draft) { setDraftsOpen(true); setError('草稿正在同步，请在草稿列表中确认后采用'); return }
    await adoptDraft(draft)
  }
  const cancelDraft = async (draft: AiDraft) => {
    try { await aiApi.cancelDraft(draft.id, draft.version); setDrafts((current) => current.map((item) => item.id === draft.id ? { ...item, status: 'CANCELLED', version: item.version + 1 } : item)); message.success('草稿已取消') }
    catch (cause) { setError(readError(cause, '草稿取消失败')) }
  }
  const selectSession = (session: AiSession) => { setActiveSession(session); setHistoryOpen(false) }
  const sessionItems = (items: AiSession[]) => <List size="small" split={false} dataSource={items} renderItem={(item) => <List.Item className={`flora-session-item ${item.id === activeSession?.id ? 'flora-session-active' : ''}`} role="button" tabIndex={0} aria-current={item.id === activeSession?.id ? 'page' : undefined} onClick={() => selectSession(item)} onKeyDown={(event) => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); selectSession(item) } }}>{item.title || '未命名会话'}</List.Item>} />

  return <aside className={`flora-sliding-panel ${open ? 'open' : ''}`} aria-hidden={!open}>
    <div className="flora-panel-header"><div className="flora-panel-title"><FloraAgent state={assistantId ? 'thinking' : 'listening'} size={28} /><h3>Flora 智能助手</h3></div><Button type="text" icon={<CloseOutlined />} aria-label="关闭智能助手" onClick={onClose} /></div>
    <div className="flora-session-bar"><Button icon={<PlusOutlined />} onClick={() => void startNewSession()}>新会话</Button><Button type="text" icon={<FileTextOutlined />} aria-label="草稿入口" onClick={() => setDraftsOpen(true)}>草稿{drafts.filter((item) => item.status === 'PENDING' || item.status === 'ACTIVE').length ? ` ${drafts.filter((item) => item.status === 'PENDING' || item.status === 'ACTIVE').length}` : ''}</Button></div>
    <div className="flora-session-list">{loading ? <Skeleton active paragraph={{ rows: 2 }} /> : sessions.length ? <><div className="flora-session-heading"><span>最近会话</span>{sessions.length > 3 && <Button type="link" size="small" aria-expanded={historyOpen} aria-controls="flora-history-drawer" onClick={() => setHistoryOpen(true)}>查看全部</Button>}</div>{sessionItems(sessions.slice(0, 3))}</> : <Empty image={<img src={emptyNoRecords} alt="" />} description="暂无会话" />}
      {historyOpen && <div id="flora-history-drawer" className="flora-history-drawer" role="dialog" aria-label="全部会话">
        <div className="flora-history-drawer-header"><strong>全部会话</strong><Button type="text" icon={<CloseOutlined />} aria-label="关闭全部会话" onClick={() => setHistoryOpen(false)} /></div>
        <div className="flora-history-drawer-list">{sessionItems(sessions)}</div>
      </div>}
    </div>
    <div className="flora-panel-body">
      {error && <Alert type="error" showIcon message={error} action={lastQuestion ? <Button size="small" onClick={() => void send(lastQuestion)}>重新生成</Button> : undefined} />}
      {todos && <Collapse className="flora-todo-collapse" ghost size="small" items={[{ key: 'todos', label: <span className="flora-todo-collapse-label">待办 <Tag>{todos.total ?? todos.items?.length ?? 0} 项</Tag>{todos.partial || todos.warnings?.length ? <Tag color="warning">部分数据不可用</Tag> : null}</span>, children: todos.items?.length ? <List className="flora-todo-list" size="small" dataSource={todos.items.slice(0, 6)} renderItem={(item) => <List.Item><Button type="link" onClick={() => { if (isAllowedRoute(item.route)) navigate(item.route) }}>{item.title}</Button></List.Item>} /> : <Empty image={<img src={emptyNoRecords} alt="" />} description="当前没有待办" /> }]} />}
      {capabilities?.navigationSuggestions?.length ? <div className="flora-navigation-row" aria-label="受控导航建议">{capabilities.navigationSuggestions.map((suggestion) => <Button key={suggestion.route} type="link" size="small" onClick={() => { if (isAllowedRoute(suggestion.route)) navigate(suggestion.route) }}>{suggestion.label}</Button>)}</div> : null}
      {messages.map((item) => <div key={item.id} className={`flora-msg-bubble ${item.role === 'USER' ? 'user' : 'bot'}`}>
        {item.role === 'ASSISTANT' && item.thinking && <Collapse ghost size="small" items={[{ key: 'thinking', label: item.content ? '思考过程' : '正在思考', children: <div>{item.thinking}</div> }]} />}
        {item.role === 'ASSISTANT' && item.content ? <div className="flora-markdown"><ReactMarkdown remarkPlugins={[remarkGfm]} components={{ a: ({ href, children }) => <a href={href} target="_blank" rel="noopener noreferrer">{children}</a> }}>{item.content}</ReactMarkdown></div> : messageContent(item)}
        {item.role === 'ASSISTANT' && item.status !== 'STREAMING' && <div className="flora-message-meta">{item.tool?.toolCode && <Tag color={toolTagColor(item.tool.status)}>{toolLabel(item.tool)}</Tag>}{item.evidence && <Tag color="processing">含事实来源</Tag>}{item.status === 'PARTIAL_SUCCESS' && <Tag color="warning">部分完成</Tag>}{item.action?.type === 'DRAFT' ? <><Button type="link" size="small" onClick={() => void adoptDraftFromAction(item.action?.draftId)}>采用并填写</Button><Button type="link" size="small" onClick={() => setDraftsOpen(true)}>查看草稿</Button></> : item.action?.route && isAllowedRoute(item.action.route) ? <Button type="link" size="small" onClick={() => navigate(item.action!.route!)}>前往页面</Button> : null}<Tooltip title="有帮助"><Button type="text" size="small" icon={<LikeOutlined />} aria-label="有帮助" disabled={Boolean(item.feedback)} onClick={() => void submitFeedback(item.id, 'HELPFUL')} /></Tooltip><Tooltip title="没有帮助"><Button type="text" size="small" icon={<DislikeOutlined />} aria-label="没有帮助" disabled={Boolean(item.feedback)} onClick={() => void submitFeedback(item.id, 'NOT_HELPFUL')} /></Tooltip></div>}
      </div>)}
    </div>
    <div className="flora-panel-footer"><div className="flora-quick-actions" aria-label="快捷草稿操作">{quickActions.map((action) => <Button key={action.key} size="small" type="text" icon={action.icon} disabled={isSending} onClick={() => void send(action.question)}>{action.label}</Button>)}</div><Space.Compact block><Input value={input} onChange={(event) => setInput(event.target.value)} onPressEnter={() => void send()} disabled={isSending} placeholder="输入你的问题" /><Button type="primary" disabled={!input.trim() || isSending} onClick={() => void send()}>发送</Button>{assistantId && <Button danger icon={<StopOutlined />} aria-label="停止生成" onClick={() => void cancel()} />}</Space.Compact></div>
    {draftsOpen && <section className="flora-draft-panel" role="dialog" aria-modal="true" aria-label="操作草稿">
      <div className="flora-draft-panel-header"><div><strong>操作草稿</strong><span>采用后会进入原业务表单，仍需由你核对并提交。</span></div><Button type="text" icon={<CloseOutlined />} aria-label="关闭操作草稿" onClick={() => setDraftsOpen(false)} /></div>
      <div className="flora-draft-panel-body"><List className="flora-draft-list" split={false} dataSource={drafts} locale={{ emptyText: <Empty image={<img src={emptyNoRecords} alt="" />} description="暂无草稿" /> }} renderItem={(draft) => <List.Item className="flora-draft-item"><div className="flora-draft-item-content"><div className="flora-draft-item-title"><strong>{draftTitle(draft.actionType)}</strong><Tag color={draft.status === 'PENDING' || draft.status === 'ACTIVE' ? 'processing' : undefined}>{draftStatusLabel(draft.status)}</Tag></div><p>{draftDescription(draft)}</p><span>有效至 {formatDraftExpiry(draft.expireTime)}</span></div>{(draft.status === 'PENDING' || draft.status === 'ACTIVE') && <div className="flora-draft-actions"><Button type="primary" size="small" icon={<CheckOutlined />} onClick={() => void adoptDraft(draft)}>采用并填写</Button><Button type="text" size="small" danger onClick={() => void cancelDraft(draft)}>取消</Button></div>}</List.Item>} /></div>
    </section>}
  </aside>
}

function toRenderMessage(item: AiMessage): RenderMessage { return { id: item.id, role: item.role === 'USER' ? 'USER' : 'ASSISTANT', content: item.contentSummary, status: item.status, sequence: item.lastSequence, evidence: item.evidence, warnings: item.warnings, errorCode: item.errorCode } }

function messageContent(item: RenderMessage): string {
  if (item.content) return item.content
  if (item.status === 'STREAMING') return item.thinking ? '' : '正在生成...'
  if (item.status === 'CANCELLED') return '已停止生成'
  if (item.status === 'FAILED') return aiErrorText(item.errorCode)
  return '暂无内容'
}

function isPlaceholderTitle(title: string): boolean {
  return title === '新会话' || title === '新对话'
}

function readError(cause: unknown, fallback: string): string {
  return cause instanceof Error ? cause.message : fallback
}

function aiErrorText(code?: string): string {
  if (code === 'AI_FORBIDDEN') return '当前账号没有该业务操作权限'
  if (code === 'AI_CONFLICT') return '当前会话或草稿已更新，请刷新后重试'
  if (code === 'AI_INVALID_REQUEST') return '当前请求不符合操作要求'
  if (code === 'AI_REQUEST_ERROR') return '当前请求未能完成，请稍后重试'
  if (code === 'AI_GATEWAY_ERROR') return 'AI 服务暂时不可用，请稍后重试'
  return code ? `生成失败：${code}` : '生成失败'
}

function isAllowedRoute(route: string): boolean {
  return ['/dashboard', '/profile', '/approvals', '/attendance', '/me/attendance', '/salary', '/reports', '/organization', '/system']
    .some((prefix) => route === prefix || route.startsWith(`${prefix}/`))
}

function routeModule(route: string): string { return route.startsWith('/me/attendance') || route.startsWith('/attendance') ? 'attendance' : route.split('/')[1] || 'dashboard' }
function asAction(value: unknown): RenderMessage['action'] { return value && typeof value === 'object' ? value as RenderMessage['action'] : undefined }
function asTool(value: unknown): RenderMessage['tool'] { return value && typeof value === 'object' ? value as RenderMessage['tool'] : undefined }
function toolLabel(tool: NonNullable<RenderMessage['tool']>): string { if (tool.status === 'SUCCESS') return '已读取真实数据'; if (tool.status === 'BLOCKED') return '当前无数据访问权限'; if (tool.status === 'FAILED') return '数据读取失败'; return '正在读取数据' }
function toolTagColor(status?: string): 'success' | 'error' | 'warning' | 'processing' { if (status === 'SUCCESS') return 'success'; if (status === 'BLOCKED' || status === 'FAILED') return 'warning'; return 'processing' }
function draftTitle(action: string): string { return ({ PROFILE_EDIT: '个人资料修改草稿', LEAVE_DRAFT: '请假申请草稿', OVERTIME_DRAFT: '加班申请草稿', REPAIR_DRAFT: '补卡申请草稿' } as Record<string, string>)[action] ?? '操作草稿' }
function draftDescription(draft: AiDraft): string {
  try {
    const payload = JSON.parse(draft.businessPayload) as Record<string, unknown>
    const range = draftRange(payload)
    const details = [typeof payload.leaveType === 'string' ? ({ ANNUAL: '年假', SICK: '病假', PERSONAL: '事假', MARRIAGE: '婚假', MATERNITY: '产假', BEREAVEMENT: '丧假', COMP_TIME: '调休' } as Record<string, string>)[payload.leaveType] ?? payload.leaveType : undefined, range, typeof payload.durationHours === 'number' ? `${payload.durationHours} 小时` : undefined, typeof payload.convertType === 'string' ? ({ PAY: '计算加班费', COMP_TIME: '转为调休' } as Record<string, string>)[payload.convertType] ?? payload.convertType : undefined, typeof payload.checkType === 'string' ? ({ ON_DUTY: '上班卡', OFF_DUTY: '下班卡' } as Record<string, string>)[payload.checkType] ?? payload.checkType : undefined, typeof payload.reason === 'string' ? payload.reason : undefined].filter(Boolean)
    return details.length ? details.join(' · ') : '可采用后跳转原业务表单继续填写'
  } catch { return '可采用后跳转原业务表单继续填写' }
}

function draftRange(payload: Record<string, unknown>): string | undefined {
  if (typeof payload.startTime === 'string' || typeof payload.endTime === 'string') return `${String(payload.startTime ?? '待确认')} 至 ${String(payload.endTime ?? '待确认')}`
  if (typeof payload.startDate === 'string' || typeof payload.endDate === 'string') return `${String(payload.startDate ?? '待确认')} 至 ${String(payload.endDate ?? '待确认')}（待补充时刻）`
  if (typeof payload.repairTime === 'string') return `补卡时间 ${payload.repairTime}`
  return undefined
}

function draftStatusLabel(status: string): string {
  return ({ PENDING: '待补充', ACTIVE: '可采用', ADOPTED: '已采用', CONSUMED: '已预填', CANCELLED: '已取消', EXPIRED: '已过期' } as Record<string, string>)[status] ?? status
}

function formatDraftExpiry(value: string): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString('zh-CN', { hour12: false })
}
