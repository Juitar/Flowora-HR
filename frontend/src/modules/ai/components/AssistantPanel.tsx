import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import { CalendarOutlined, CheckOutlined, ClockCircleOutlined, CloseOutlined, DislikeOutlined, FileDoneOutlined, FileTextOutlined, LikeOutlined, PlusOutlined, StopOutlined } from '@ant-design/icons'
import { Alert, Button, Collapse, Form, Input, List, Modal, Select, Skeleton, Space, Tag, Tooltip, message } from 'antd'
import { useCallback, useEffect, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { FloraAgent, type FloraState } from '../../../shared/components/FloraAgent'
import { aiApi, reconnectAiMessage, streamAiMessage, type AiCapabilities, type AiDraft, type AiMessage, type AiSession, type AiStreamEvent, type AiTodos } from '../api'
import { createAiSendGate } from '../sendGate'
import { acceptAiSequence } from '../streamSequence'
import { buildAiPageContext } from '../pageContextRegistry'
import { createAiSessionLoadGuard } from '../sessionLoadGuard'
import { terminalState } from '../streamMachine'
import { useAiAssistantStore, type AiStreamState } from '../store'

type ToolState = { toolCode?: string; status?: string; warning?: string }
type AssistantAction = { type?: string; route?: string; label?: string; actionType?: string; status?: string; draftId?: string; version?: number }
type RenderMessage = { id: string; role: 'USER' | 'ASSISTANT'; content: string; thinking?: string; status: string; sequence?: number; evidence?: string; warnings?: string; tools?: ToolState[]; actions?: AssistantAction[]; errorCode?: string; feedback?: string }

export function AssistantPanel({ open, onClose, onStateChange }: { open: boolean; onClose: () => void; onStateChange: (state: FloraState) => void }) {
  const location = useLocation()
  const navigate = useNavigate()
  const [sessions, setSessions] = useState<AiSession[]>([])
  const [messages, setMessages] = useState<RenderMessage[]>([])
  const [messagesLoading, setMessagesLoading] = useState(false)
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [lastQuestion, setLastQuestion] = useState<string | null>(null)
  const [historyOpen, setHistoryOpen] = useState(false)
  const [draftsOpen, setDraftsOpen] = useState(false)
  const [capabilities, setCapabilities] = useState<AiCapabilities | null>(null)
  const [todos, setTodos] = useState<AiTodos | null>(null)
  const [reportingMessageId, setReportingMessageId] = useState<string | null>(null)
  const [reportForm] = Form.useForm<{ reasonCode: string; comment?: string }>()
  const skipMessageLoadFor = useRef<string | null>(null)
  const sessionLoadGuard = useRef(createAiSessionLoadGuard())
  const sendGate = useRef(createAiSendGate())
  const streamGeneration = useRef(0)
  const { activeSessionId, assistantMessageId: assistantId, streamState, drafts, pageContext,
    setActiveSessionId, setStream, setDrafts, setPageContext, clearStream } = useAiAssistantStore()
  const activeSession = sessions.find((item) => item.id === activeSessionId) ?? null
  const isSending = Boolean(assistantId) || submitting
  const quickActions = [
    { key: 'leave', label: '请假', icon: <CalendarOutlined />, question: '帮我准备请假申请' },
    { key: 'overtime', label: '加班', icon: <ClockCircleOutlined />, question: '帮我准备加班申请' },
    { key: 'repair', label: '补卡', icon: <FileDoneOutlined />, question: '帮我准备补卡申请' },
  ]

  const loadSessions = useCallback(async () => {
    const loadToken = sessionLoadGuard.current.begin()
    setLoading(true); setError(null)
    try {
      const next = await aiApi.sessions()
      if (!sessionLoadGuard.current.isCurrent(loadToken)) return
      setSessions(next)
      if (activeSessionId && !next.some((item) => item.id === activeSessionId)) setActiveSessionId(null)
    }
    catch (error) { setError(error instanceof Error ? error.message : 'AI 会话加载失败') } finally { setLoading(false) }
  }, [activeSessionId, setActiveSessionId])
  useEffect(() => { if (open) void loadSessions() }, [loadSessions, open])
  useEffect(() => {
    if (!open) return
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key !== 'Escape') return
      if (draftsOpen) setDraftsOpen(false)
      else if (historyOpen) setHistoryOpen(false)
      else onClose()
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [draftsOpen, historyOpen, onClose, open])
  useEffect(() => {
    const context = buildAiPageContext({ route: location.pathname, search: location.search, pageName: document.title, contextVersion: (pageContext?.contextVersion ?? 0) + 1 })
    setPageContext(context)
    if (!open) return
    let cancelled = false
    void aiApi.capabilities(context).then((value) => { if (!cancelled) setCapabilities(value) }).catch((cause) => { if (!cancelled) setError(readError(cause, '能力发现失败')) })
    void aiApi.pageSuggestions(context).then((value) => { if (!cancelled) setCapabilities((current) => current ? { ...current, suggestedQuestions: value.suggestions } : current) }).catch(() => undefined)
    void aiApi.todos().then((value) => { if (!cancelled) setTodos(value) }).catch(() => { if (!cancelled) setTodos(null) })
    void aiApi.drafts().then((value) => { if (!cancelled) setDrafts(value) }).catch(() => { if (!cancelled) setDrafts([]) })
    return () => { cancelled = true }
  }, [location.pathname, location.search, open, setPageContext])
  useEffect(() => {
    if (!activeSession) { setMessages([]); setMessagesLoading(false); return }
    if (skipMessageLoadFor.current === activeSession.id) { skipMessageLoadFor.current = null; return }
    let cancelled = false
    setMessagesLoading(true)
    void aiApi.messages(activeSession.id).then((items) => { if (!cancelled) setMessages((current) => mergeServerMessages(current, items.map(toRenderMessage))) }).catch((error) => { if (!cancelled) setError(error instanceof Error ? error.message : '消息加载失败') }).finally(() => { if (!cancelled) setMessagesLoading(false) })
    return () => { cancelled = true }
  }, [activeSession])

  useEffect(() => {
    if (!open || !assistantId || streamState !== 'reconnecting') return
    const messageId = assistantId
    const controller = new AbortController()
    setStream({ streamAbort: controller })
    const applyRecoveredEvent = (name: string, event: AiStreamEvent) => {
      const state = useAiAssistantStore.getState()
      const sequenceResult = acceptAiSequence(state.lastSequence, event.sequence)
      if (sequenceResult === 'duplicate') return
      if (sequenceResult === 'gap') throw new Error('恢复流仍存在事件缺口')
      setStream({ lastSequence: event.sequence, lastEventId: `${event.requestId ?? 'recover'}:${event.sequence}` })
      if (name === 'content.delta') setMessages((current) => current.map((item) => item.id === event.messageId ? event.deltaType === 'THINKING' ? { ...item, thinking: (item.thinking ?? '') + (event.delta ?? '') } : { ...item, content: item.content + (event.delta ?? '') } : item))
      if (name === 'message.end' || name === 'error') {
        const status = name === 'error' ? 'FAILED' : event.status
        setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, status, errorCode: event.errorCode, sequence: event.sequence } : item))
        setStream({ assistantMessageId: null, streamAbort: null, streamState: terminalState(status) })
      }
    }
    void reconnectAiMessage({ messageId, afterSequence: Math.max(0, useAiAssistantStore.getState().lastSequence), signal: controller.signal, onEvent: applyRecoveredEvent })
      .catch(async () => {
        if (controller.signal.aborted) return
        try {
          const stored = await aiApi.message(messageId)
          setMessages((current) => current.map((item) => item.id === stored.id ? toRenderMessage(stored) : item))
          setStream({ assistantMessageId: null, streamAbort: null, streamState: terminalState(stored.status) })
        } catch (cause) { setError(readError(cause, 'AI 流恢复失败')); setStream({ assistantMessageId: null, streamAbort: null, streamState: 'failed' }) }
      })
    return () => controller.abort()
  }, [assistantId, open, setStream, streamState])

  const createSession = async (): Promise<AiSession | undefined> => {
    sessionLoadGuard.current.invalidate()
    try { const created = await aiApi.createSession('新会话', location.pathname); skipMessageLoadFor.current = created.id; setSessions((current) => [created, ...current]); setActiveSessionId(created.id); setMessages([]); return created }
    catch (error) { setError(error instanceof Error ? error.message : '创建会话失败'); return undefined }
  }
  const waitForTerminal = async (messageId: string): Promise<AiMessage> => {
    for (let attempt = 0; attempt < 40; attempt += 1) {
      const stored = await aiApi.message(messageId)
      if (['SUCCESS', 'PARTIAL_SUCCESS', 'FAILED', 'BLOCKED', 'CANCELLED'].includes(stored.status)) return stored
      await new Promise((resolve) => window.setTimeout(resolve, 250))
    }
    throw new Error('取消请求已接受，消息仍在结束中，请稍后刷新')
  }
  const releaseSend = (generation: number) => {
    if (streamGeneration.current !== generation) return
    sendGate.current.release()
    setSubmitting(false)
  }
  const clearLocalStream = () => {
    streamGeneration.current += 1
    setSubmitting(false)
    sendGate.current.release()
    clearStream()
  }
  const syncTerminalMessage = (messageId: string) => {
    void aiApi.message(messageId).then((stored) => setMessages((current) => current.map((item) => item.id === stored.id ? { ...item, ...toRenderMessage(stored), tools: item.tools, actions: item.actions, thinking: item.thinking, feedback: item.feedback } : item))).catch(() => undefined)
  }
  const startNewSession = async () => {
    const runningMessageId = assistantId
    setError(null)
    setInput('')
    if (runningMessageId) {
      await aiApi.cancel(runningMessageId).catch(() => undefined)
      await waitForTerminal(runningMessageId).catch(() => undefined)
    }
    clearLocalStream()
    await createSession()
  }
  const send = async (question = input.trim()) => {
    if (!question || assistantId || !sendGate.current.tryAcquire()) return
    const generation = ++streamGeneration.current
    const streamAbort = new AbortController()
    setStream({ streamAbort, streamState: 'connecting', lastSequence: -1, lastEventId: null })
    let idleTimer: number | undefined
    let terminalPoll: number | undefined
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
      let lastSequence = useAiAssistantStore.getState().lastSequence
      let terminal = false
      let pollingTerminal = false
      const watchTerminal = (messageId: string) => {
        if (terminalPoll !== undefined) return
        terminalPoll = window.setInterval(() => {
          if (terminal || pollingTerminal) return
          pollingTerminal = true
          void aiApi.message(messageId).then((stored) => {
            if (terminal || ['PENDING', 'STREAMING'].includes(stored.status)) return
            terminal = true
            setMessages((current) => current.map((item) => item.id === stored.id ? { ...item, ...toRenderMessage(stored), tools: item.tools, actions: item.actions, thinking: item.thinking, feedback: item.feedback } : item))
            setStream({ assistantMessageId: null, streamState: terminalState(stored.status) })
            onStateChange(stored.status === 'SUCCESS' ? 'happy' : 'concerned')
            streamAbort.abort()
          }).catch(() => undefined).finally(() => { pollingTerminal = false })
        }, 2_000)
      }
      const applyEvent = (name: string, event: AiStreamEvent) => {
        if (streamGeneration.current !== generation) return
        refreshIdleTimer()
        const sequenceResult = acceptAiSequence(lastSequence, event.sequence)
        if (sequenceResult === 'duplicate') return
        if (sequenceResult === 'gap') { setStream({ streamState: 'reconnecting' }); throw new Error('AI 流事件序号不连续') }
        lastSequence = event.sequence
        streamMessageId = event.messageId
        streamRequestId = event.requestId
        setStream({ assistantMessageId: event.messageId, lastSequence: event.sequence, lastEventId: `${event.requestId ?? 'stream'}:${event.sequence}`, streamState: 'streaming' })
        if (name === 'message.start') { setMessages((current) => current.some((item) => item.id === event.messageId) ? current : [...current, { id: event.messageId, role: 'ASSISTANT', content: '', status: 'STREAMING', sequence: event.sequence }]); watchTerminal(event.messageId); return }
        if (name === 'content.delta') setMessages((current) => current.map((item) => item.id === event.messageId ? event.deltaType === 'THINKING' ? { ...item, thinking: (item.thinking ?? '') + (event.delta ?? ''), sequence: event.sequence } : { ...item, content: item.content + (event.delta ?? ''), sequence: event.sequence } : item))
        if (name === 'tool.start' || name === 'tool.end') setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, tools: appendTool(item.tools, asTool(event.action)), thinking: `${toolTrace(event.action)}${name === 'tool.end' ? '完成' : '中'}`, sequence: event.sequence } : item))
        if (name === 'evidence') setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, evidence: JSON.stringify(event.evidence), sequence: event.sequence } : item))
        if (name === 'action') {
          const actions = asActions(event.action)
          setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, actions: appendActions(item.actions, actions), sequence: event.sequence } : item))
          if (actions.some((action) => action.type === 'DRAFT')) {
            void aiApi.drafts().then(setDrafts).catch(() => undefined)
            setDraftsOpen(true)
          }
        }
        if (name === 'message.end') { terminal = true; setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, status: event.status, sequence: event.sequence, warnings: event.warnings ? JSON.stringify(event.warnings) : item.warnings } : item)); syncTerminalMessage(event.messageId); void aiApi.drafts().then(setDrafts).catch(() => undefined); setStream({ assistantMessageId: null, streamState: terminalState(event.status) }); onStateChange(event.status === 'SUCCESS' ? 'happy' : 'concerned') }
        if (name === 'error') { terminal = true; setMessages((current) => current.map((item) => item.id === event.messageId ? { ...item, status: 'FAILED', errorCode: event.errorCode, sequence: event.sequence } : item)); setStream({ assistantMessageId: null, streamState: 'failed' }); setError(aiErrorText(event.errorCode)); onStateChange('concerned') }
      }
      const recover = async () => {
        if (!streamMessageId) return false
        setStream({ streamState: 'reconnecting' })
        try { await reconnectAiMessage({ messageId: streamMessageId, afterSequence: Math.max(lastSequence, 0), requestId: streamRequestId, signal: streamAbort.signal, onEvent: applyEvent }); return terminal }
        catch {
          const stored = await aiApi.message(streamMessageId)
          setMessages((current) => current.map((item) => item.id === stored.id ? toRenderMessage(stored) : item))
          terminal = true; setStream({ assistantMessageId: null, streamState: terminalState(stored.status) })
          return true
        }
      }
      try {
        const context = pageContext ?? buildAiPageContext({ route: location.pathname, search: location.search, pageName: document.title, contextVersion: 1 })
        await streamAiMessage({ sessionId: session.id, question, context, signal: streamAbort.signal, onEvent: applyEvent })
        if (!terminal && !(await recover())) throw new Error('AI 流提前结束')
      } catch (cause) {
        if (streamGeneration.current !== generation) return
        if (streamAbort.signal.aborted) {
          const recoverableId = useAiAssistantStore.getState().assistantMessageId ?? streamMessageId
          if (recoverableId) {
            try {
              const stored = await aiApi.message(recoverableId)
              setMessages((current) => current.map((item) => item.id === stored.id ? toRenderMessage(stored) : item))
              if (stored.status !== 'PENDING' && stored.status !== 'STREAMING') {
                setStream({ assistantMessageId: null, streamState: terminalState(stored.status) })
              } else {
                setError('AI 流连接超时，已停止本地等待。请稍后在会话历史查看结果或重新提问。')
                setStream({ assistantMessageId: null, streamState: 'failed' })
                onStateChange('concerned')
              }
            } catch {
              setError('AI 流连接中断，未能确认消息终态。请稍后在会话历史查看结果。')
              setStream({ assistantMessageId: null, streamState: 'failed' })
              onStateChange('concerned')
            }
          } else { setError('AI 流连接在消息初始化前中断，请刷新会话历史确认结果。'); setStream({ assistantMessageId: null, streamState: 'failed' }); onStateChange('concerned') }
          return
        }
        try { if (!terminal && await recover()) return } catch { /* handled below */ }
        setError(readError(cause, 'AI 请求失败')); setStream({ assistantMessageId: null, streamState: 'failed' }); onStateChange('concerned')
      }
    } finally {
      if (idleTimer !== undefined) window.clearTimeout(idleTimer)
      if (terminalPoll !== undefined) window.clearInterval(terminalPoll)
      if (useAiAssistantStore.getState().streamAbort === streamAbort) setStream({ streamAbort: null })
      releaseSend(generation)
    }
  }
  const cancel = async () => {
    if (!assistantId) return
    const messageId = assistantId
    try {
      await aiApi.cancel(messageId)
      setStream({ streamState: 'reconnecting' })
      const stored = await waitForTerminal(messageId)
      setMessages((current) => current.map((item) => item.id === messageId ? toRenderMessage(stored) : item))
      setStream({ assistantMessageId: null, streamState: terminalState(stored.status) })
      onStateChange(stored.status === 'CANCELLED' ? 'listening' : 'concerned')
    } catch (error) { setError(error instanceof Error ? error.message : '停止生成失败') }
  }
  const submitFeedback = async (id: string, type: 'HELPFUL' | 'NOT_HELPFUL') => { try { await aiApi.feedback(id, type); setMessages((current) => current.map((item) => item.id === id ? { ...item, feedback: type } : item)); message.success('感谢你的反馈') } catch (cause) { setError(readError(cause, '反馈提交失败')) } }
  const adoptDraft = async (draft: AiDraft) => { try { const adopted = await aiApi.adoptDraft(draft.id, draft.version); if (!isAllowedRoute(adopted.redirectRoute)) throw new Error('AI 返回了未授权的跳转地址'); clearLocalStream(); setDrafts(drafts.map((item) => item.id === draft.id ? { ...item, status: 'ADOPTED', version: item.version + 1 } : item)); setDraftsOpen(false); navigate(adopted.redirectRoute, { state: { aiPrefillToken: adopted.prefillToken, aiPrefillExpiresAt: adopted.expiresAt } }) } catch (cause) { setError(readError(cause, '草稿采用失败')) } }
  const adoptDraftFromAction = async (draftId?: string) => {
    const draft = drafts.find((item) => item.id === draftId)
    if (!draft) { setDraftsOpen(true); setError('草稿正在同步，请在草稿列表中确认后采用'); return }
    await adoptDraft(draft)
  }
  const cancelDraft = async (draft: AiDraft) => {
    try { await aiApi.cancelDraft(draft.id, draft.version); setDrafts(drafts.map((item) => item.id === draft.id ? { ...item, status: 'CANCELLED', version: item.version + 1 } : item)); message.success('草稿已取消') }
    catch (cause) { setError(readError(cause, '草稿取消失败')) }
  }
  const selectSession = (session: AiSession) => { if (isSending) return; setActiveSessionId(session.id); setHistoryOpen(false) }
  const closeSession = async () => {
    if (!activeSession) return
    try {
      const closed = await aiApi.updateSession(activeSession.id, undefined, activeSession.version, 'CLOSED')
      setSessions((current) => current.map((item) => item.id === closed.id ? closed : item))
      setActiveSessionId(null); setMessages([])
    } catch (cause) { setError(readError(cause, '会话关闭失败')) }
  }
  const reportMessage = async () => {
    if (!reportingMessageId) return
    try {
      const value = await reportForm.validateFields()
      await aiApi.feedback(reportingMessageId, 'REPORTED', value.reasonCode, value.comment)
      setMessages((current) => current.map((item) => item.id === reportingMessageId ? { ...item, feedback: 'REPORTED' } : item))
      setReportingMessageId(null); reportForm.resetFields(); message.success('已提交报告')
    } catch (cause) { if (cause instanceof Error) setError(readError(cause, '报告提交失败')) }
  }
  const sessionItems = (items: AiSession[]) => <List size="small" split={false} dataSource={items} renderItem={(item) => <List.Item className={`flora-session-item ${item.id === activeSession?.id ? 'flora-session-active' : ''}`} role="button" tabIndex={0} aria-current={item.id === activeSession?.id ? 'page' : undefined} onClick={() => selectSession(item)} onKeyDown={(event) => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); selectSession(item) } }}>{item.title || '未命名会话'}</List.Item>} />

  return <aside className={`flora-sliding-panel ${open ? 'open' : ''}`} aria-hidden={!open}>
    <div className="flora-panel-header"><div className="flora-panel-title"><FloraAgent state={assistantId ? 'thinking' : 'listening'} size={28} /><h3>Flora 智能助手</h3><Tag>{streamStateLabel(streamState)}</Tag></div><Button type="text" icon={<CloseOutlined />} aria-label="关闭智能助手" onClick={onClose} /></div>
    <div className="flora-session-bar"><Button icon={<PlusOutlined />} onClick={() => void startNewSession()}>新会话</Button><Button type="text" icon={<FileTextOutlined />} aria-label="草稿入口" onClick={() => setDraftsOpen(true)}>草稿{drafts.filter((item) => item.status === 'PENDING' || item.status === 'ACTIVE').length ? ` ${drafts.filter((item) => item.status === 'PENDING' || item.status === 'ACTIVE').length}` : ''}</Button>{activeSession?.status === 'ACTIVE' && <Button type="text" danger disabled={isSending} onClick={() => void closeSession()}>关闭会话</Button>}</div>
    <div className="flora-session-list">{loading ? <Skeleton active paragraph={{ rows: 2 }} /> : sessions.length ? <><div className="flora-session-heading"><span>最近会话</span>{sessions.length > 3 && <Button type="link" size="small" aria-expanded={historyOpen} aria-controls="flora-history-drawer" onClick={() => setHistoryOpen(true)}>查看全部</Button>}</div>{sessionItems(sessions.slice(0, 3))}</> : <FloworaEmptyState variant="records" title="暂无会话" />}
      {historyOpen && <div id="flora-history-drawer" className="flora-history-drawer" role="dialog" aria-label="全部会话">
        <div className="flora-history-drawer-header"><strong>全部会话</strong><Button type="text" icon={<CloseOutlined />} aria-label="关闭全部会话" onClick={() => setHistoryOpen(false)} /></div>
        <div className="flora-history-drawer-list">{sessionItems(sessions)}</div>
      </div>}
    </div>
    <div className="flora-panel-body">
      {error && <Alert type="error" showIcon message={error} action={lastQuestion ? <Button size="small" onClick={() => void send(lastQuestion)}>重新生成</Button> : undefined} />}
      {todos && <Collapse className="flora-todo-collapse" ghost size="small" items={[{ key: 'todos', label: <span className="flora-todo-collapse-label">待办 <Tag>{todos.total ?? todos.items?.length ?? 0} 项</Tag>{todos.partial || todos.warnings?.length ? <Tag color="warning">部分数据不可用</Tag> : null}</span>, children: todos.items?.length ? <List className="flora-todo-list" size="small" dataSource={todos.items.slice(0, 6)} renderItem={(item) => <List.Item><Button type="link" onClick={() => { if (isAllowedRoute(item.route)) navigate(item.route) }}>{item.title}</Button></List.Item>} /> : <FloworaEmptyState variant="records" title="当前没有待办" /> }]} />}
      {capabilities?.navigationSuggestions?.length ? <div className="flora-navigation-row" aria-label="受控导航建议">{capabilities.navigationSuggestions.map((suggestion) => <Button key={suggestion.route} type="link" size="small" onClick={() => { if (isAllowedRoute(suggestion.route)) navigate(suggestion.route) }}>{suggestion.label ?? suggestion.text ?? '前往页面'}</Button>)}</div> : null}
      {capabilities?.suggestedQuestions?.length ? <div className="flora-quick-actions" aria-label="建议问题">{capabilities.suggestedQuestions.filter((item) => item.type === 'ASK').map((item) => <Button key={`${item.route}:${item.text}`} size="small" disabled={isSending} onClick={() => void send(item.text)}>{item.text}</Button>)}</div> : null}
      {messagesLoading ? <Skeleton active paragraph={{ rows: 4 }} /> : messages.map((item) => <div key={item.id} className={`flora-msg-bubble ${item.role === 'USER' ? 'user' : 'bot'}`}>
        {item.role === 'ASSISTANT' && item.thinking && <Collapse ghost size="small" items={[{ key: 'thinking', label: item.content ? '思考过程' : '正在思考', children: <div>{item.thinking}</div> }]} />}
        {item.role === 'ASSISTANT' && item.content ? <div className="flora-markdown"><ReactMarkdown remarkPlugins={[remarkGfm]} components={{ a: ({ href, children }) => <a href={href} target="_blank" rel="noopener noreferrer">{children}</a> }}>{item.content}</ReactMarkdown></div> : messageContent(item)}
        {item.role === 'ASSISTANT' && item.status !== 'STREAMING' && <div className="flora-message-meta">{item.tools?.length ? <Tag bordered={false}>已调用工具</Tag> : null}{item.actions?.map((action, index) => action.type === 'DRAFT' ? <Button key={`draft:${action.draftId ?? index}`} type="link" size="small" onClick={() => void adoptDraftFromAction(action.draftId)}>采用并填写</Button> : action.type === 'NAVIGATE' && action.route && isAllowedRoute(action.route) ? <Button key={`navigate:${action.route}`} type="link" size="small" onClick={() => navigate(action.route!)}>{action.label ?? '前往页面'}</Button> : null)}{item.actions?.some((action) => action.type === 'DRAFT') && <Button type="link" size="small" onClick={() => setDraftsOpen(true)}>查看草稿</Button>}<Tooltip title="有帮助"><Button type={item.feedback === 'HELPFUL' ? 'primary' : 'text'} size="small" icon={<LikeOutlined />} aria-label="有帮助" onClick={() => void submitFeedback(item.id, 'HELPFUL')} /></Tooltip><Tooltip title="没有帮助"><Button type={item.feedback === 'NOT_HELPFUL' ? 'primary' : 'text'} size="small" icon={<DislikeOutlined />} aria-label="没有帮助" onClick={() => void submitFeedback(item.id, 'NOT_HELPFUL')} /></Tooltip><Button type="text" size="small" danger aria-label="报告回答" onClick={() => setReportingMessageId(item.id)}>报告</Button></div>}
      </div>)}
    </div>
    <div className="flora-panel-footer"><div className="flora-quick-actions" aria-label="快捷草稿操作">{quickActions.map((action) => <Button key={action.key} size="small" type="text" icon={action.icon} disabled={isSending} onClick={() => void send(action.question)}>{action.label}</Button>)}</div><Space.Compact block><Input value={input} onChange={(event) => setInput(event.target.value)} onPressEnter={() => void send()} disabled={isSending} placeholder="输入你的问题" /><Button type="primary" disabled={!input.trim() || isSending} onClick={() => void send()}>发送</Button>{assistantId && <Button danger icon={<StopOutlined />} aria-label="停止生成" onClick={() => void cancel()} />}</Space.Compact></div>
    {draftsOpen && <section className="flora-draft-panel" role="dialog" aria-modal="true" aria-label="操作草稿">
      <div className="flora-draft-panel-header"><div><strong>操作草稿</strong><span>采用后会进入原业务表单，仍需由你核对并提交。</span></div><Button type="text" icon={<CloseOutlined />} aria-label="关闭操作草稿" onClick={() => setDraftsOpen(false)} /></div>
      <div className="flora-draft-panel-body"><List className="flora-draft-list" split={false} dataSource={drafts} locale={{ emptyText: <FloworaEmptyState variant="records" title="暂无草稿" /> }} renderItem={(draft) => <List.Item className="flora-draft-item"><div className="flora-draft-item-content"><div className="flora-draft-item-title"><strong>{draftTitle(draft.actionType)}</strong><Tag color={draft.status === 'PENDING' || draft.status === 'ACTIVE' ? 'processing' : undefined}>{draftStatusLabel(draft.status)}</Tag></div><p>{draftDescription(draft)}</p><span>有效至 {formatDraftExpiry(draft.expireTime)}</span></div>{(draft.status === 'PENDING' || draft.status === 'ACTIVE') && <div className="flora-draft-actions"><Button type="primary" size="small" icon={<CheckOutlined />} onClick={() => void adoptDraft(draft)}>采用并填写</Button><Button type="text" size="small" danger onClick={() => void cancelDraft(draft)}>取消</Button></div>}</List.Item>} /></div>
    </section>}
    <Modal title="报告回答" open={Boolean(reportingMessageId)} onCancel={() => { setReportingMessageId(null); reportForm.resetFields() }} onOk={() => void reportMessage()} okText="提交报告" cancelText="取消" destroyOnClose>
      <Form form={reportForm} layout="vertical"><Form.Item name="reasonCode" label="原因" rules={[{ required: true, message: '请选择原因' }]}><Select options={[{ value: 'WRONG_DATA', label: '数据不正确' }, { value: 'UNSAFE', label: '内容不安全' }, { value: 'IRRELEVANT', label: '答非所问' }]} /></Form.Item><Form.Item name="comment" label="说明" rules={[{ max: 500, message: '说明不能超过 500 字' }]}><Input.TextArea rows={3} maxLength={500} showCount /></Form.Item></Form>
    </Modal>
  </aside>
}

function toRenderMessage(item: AiMessage): RenderMessage { return { id: item.id, role: item.role === 'USER' ? 'USER' : 'ASSISTANT', content: item.contentSummary, status: item.status, sequence: item.lastSequence, evidence: item.evidence, warnings: item.warnings, errorCode: item.errorCode } }

function mergeServerMessages(current: RenderMessage[], incoming: RenderMessage[]): RenderMessage[] {
  const pendingUsers = current.filter((item) => item.role === 'USER' && !incoming.some((saved) => saved.role === 'USER' && saved.content === item.content))
  return [...incoming, ...pendingUsers]
}

function messageContent(item: RenderMessage): string {
  if (item.content) return item.content
  if (item.status === 'STREAMING') return item.thinking ? '' : '正在生成...'
  if (item.status === 'CANCELLED') return '已停止生成'
  if (item.status === 'FAILED') return aiErrorText(item.errorCode)
  return '回答未能写入，请重新生成。'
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
  return ['/dashboard', '/profile', '/approvals', '/attendance', '/me/attendance', '/salary', '/reports', '/organization', '/system', '/hr/flows']
    .some((prefix) => route === prefix || route.startsWith(`${prefix}/`))
}

function asActions(value: unknown): AssistantAction[] {
  const candidates = Array.isArray(value) ? value : [value]
  return candidates.filter((candidate): candidate is AssistantAction => {
    if (!candidate || typeof candidate !== 'object') return false
    const action = candidate as AssistantAction
    if (!action.type || !['DRAFT', 'NAVIGATE', 'INTENT'].includes(action.type)) { console.warn('Ignored unknown AI action'); return false }
    return true
  })
}
function appendActions(current: AssistantAction[] | undefined, next: AssistantAction[]): AssistantAction[] { return [...(current ?? []), ...next.filter((action) => !(current ?? []).some((item) => item.type === action.type && item.route === action.route && item.draftId === action.draftId))] }
function asTool(value: unknown): ToolState | undefined { return value && typeof value === 'object' ? value as ToolState : undefined }
function appendTool(current: ToolState[] | undefined, next: ToolState | undefined): ToolState[] { if (!next?.toolCode) return current ?? []; return [...(current ?? []).filter((tool) => tool.toolCode !== next.toolCode), next] }
function toolTrace(value: unknown): string { const code = asTool(value)?.toolCode; return ({ 'employee.search': '根据姓名检索员工', 'attendance.mySummary': '读取考勤摘要', 'self.todos': '汇总待办', 'process.myTodos': '查询审批待办' } as Record<string, string>)[code ?? ''] ?? '查询业务数据' }
function streamStateLabel(state: AiStreamState): string { return ({ idle: '就绪', connecting: '连接中', streaming: '生成中', reconnecting: '恢复中', partial: '部分完成', cancelled: '已取消', failed: '失败' } as Record<AiStreamState, string>)[state] }
function draftTitle(action: string): string { return ({ PROFILE_EDIT: '个人资料修改草稿', LEAVE_DRAFT: '请假申请草稿', OVERTIME_DRAFT: '加班申请草稿', REPAIR_DRAFT: '补卡申请草稿', RESIGNATION_DRAFT: '离职申请草稿' } as Record<string, string>)[action] ?? '操作草稿' }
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
