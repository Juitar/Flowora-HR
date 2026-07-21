import { AppstoreOutlined, ArrowRightOutlined, AuditOutlined, BellOutlined, BulbOutlined, CalendarOutlined, CheckCircleFilled, ClockCircleOutlined, FileTextOutlined, ReloadOutlined, TeamOutlined, UserOutlined, WalletOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Skeleton, Space, Tag, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main.svg?react'
import LeafBlue from '../../../assets/illustrations/elements/leaf-variants/leaf-blue.svg?react'
import LeafPurple from '../../../assets/illustrations/elements/leaf-variants/leaf-purple.svg?react'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import { FloraAgent } from '../../../shared/components/FloraAgent'
import { attendanceApi, AttendanceApiError } from '../../attendance/api/attendanceApi'
import { attendanceRecordStatusLabel, attendanceAbnormalReasonLabel } from '../../attendance/displayLabels'
import type { CheckinResult, TodayCheckinStatus } from '../../attendance/types/attendance'
import type { PermissionMenu } from '../../auth/types'
import { useAuthStore } from '../../auth/store'
import { aiApi } from '../../ai/api'
import { useNotifications } from '../../notification/hooks/useNotifications'
import type { NotificationMessage } from '../../notification/types'
import { profileApi } from '../../profile/api'

type AiTodoData = { approvals?: unknown[]; attendance?: Record<string, unknown>; payslips?: unknown[]; warnings?: string[] }

export default function DashboardPage() {
  const navigate = useNavigate()
  const user = useAuthStore((state) => state.user)
  const menus = useAuthStore((state) => state.menus)
  const permissions = useAuthStore((state) => state.permissions)
  const [dashboard, setDashboard] = useState<Record<string, unknown> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [checkinPending, setCheckinPending] = useState(false)
  const [checkinResult, setCheckinResult] = useState<CheckinResult | null>(null)
  const [checkinStatus, setCheckinStatus] = useState<TodayCheckinStatus | null>(null)
  const [checkinStatusLoading, setCheckinStatusLoading] = useState(false)
  const [checkinStatusError, setCheckinStatusError] = useState<string | null>(null)
  const [todos, setTodos] = useState<AiTodoData | null>(null)
  const [todoLoading, setTodoLoading] = useState(false)
  const [todoError, setTodoError] = useState<string | null>(null)
  const notifications = useNotifications(true)
  const canCheckin = permissions.includes('att:record:checkin')
  const canReadTodos = permissions.includes('ai:assistant:todo:view')
  const allowedPaths = useMemo(() => flattenPaths(menus), [menus])
  const canOpenAttendanceRecords = allowedPaths.some((path) => path === '/attendance/records' || path.startsWith('/attendance/records/'))
  const quickEntries = useMemo(() => flattenMenus(menus).filter((item) => item.path && item.path !== '/dashboard' && item.path !== '/profile' && item.path !== '/system').slice(0, 6), [menus])
  const profileName = profileDisplayName(dashboard) ?? user?.realName ?? user?.employeeNo ?? '同事'

  const reload = useCallback(async () => {
    setLoading(true); setError(null)
    try { setDashboard(await profileApi.dashboard()) } catch (cause) { setError(cause instanceof Error ? cause.message : '个人摘要加载失败') } finally { setLoading(false) }
  }, [])
  const loadTodos = useCallback(async () => {
    if (!canReadTodos) return
    setTodoLoading(true); setTodoError(null)
    try { setTodos(await aiApi.todos()) } catch (cause) { setTodoError(cause instanceof Error ? cause.message : '待办加载失败') } finally { setTodoLoading(false) }
  }, [canReadTodos])
  const loadCheckinStatus = useCallback(async () => {
    if (!canCheckin) return
    setCheckinStatusLoading(true)
    setCheckinStatusError(null)
    try {
      setCheckinStatus(await attendanceApi.todayCheckinStatus())
    } catch (cause) {
      setCheckinStatus(null)
      setCheckinStatusError(cause instanceof Error ? cause.message : '今日打卡状态加载失败')
    } finally {
      setCheckinStatusLoading(false)
    }
  }, [canCheckin])

  useEffect(() => { void reload() }, [reload])
  useEffect(() => { void loadTodos() }, [loadTodos])
  useEffect(() => {
    if (!canCheckin) return
    void loadCheckinStatus()
    let timer = 0
    const scheduleNextDay = () => {
      const now = new Date()
      const next = new Date(now)
      next.setHours(24, 0, 1, 0)
      timer = window.setTimeout(() => {
        setCheckinResult(null)
        void loadCheckinStatus()
        scheduleNextDay()
      }, next.getTime() - now.getTime())
    }
    scheduleNextDay()
    return () => window.clearTimeout(timer)
  }, [canCheckin, loadCheckinStatus])

  const checkin = async () => {
    const checkType = checkinStatus?.nextAction
    if (checkType !== 'ON_DUTY' && checkType !== 'OFF_DUTY') return
    setCheckinPending(true)
    try {
      const position = await currentPosition()
      const result = await attendanceApi.checkin({ checkType, deviceId: browserDeviceId(), longitude: position.coords.longitude, latitude: position.coords.latitude })
      setCheckinResult(result)
      message.success(result.reason || `${checkType === 'ON_DUTY' ? '上班' : '下班'}打卡已提交`)
      await Promise.all([reload(), loadCheckinStatus()])
    } catch (cause) {
      message.error(cause instanceof AttendanceApiError ? cause.message : cause instanceof Error ? cause.message : `${checkType === 'ON_DUTY' ? '上班' : '下班'}打卡失败`)
    } finally { setCheckinPending(false) }
  }
  const openNotification = async (item: NotificationMessage) => {
    try { await notifications.markRead(item) } catch (cause) { message.error(cause instanceof Error ? cause.message : '消息已读失败'); return }
    if (item.linkUrl?.startsWith('/')) navigate(item.linkUrl)
    else window.dispatchEvent(new Event('open-notifications'))
  }

  return <main className="dashboard-page today-workbench" aria-label="今日人事工作台">
    <section className="dashboard-top-grid">
      <section className="dashboard-hero glass-card">
        <div className="dashboard-hero-copy"><span className="dashboard-kicker"><BulbOutlined /> FLOWORA TODAY</span><Typography.Title level={1}>你好，{profileName}</Typography.Title><Typography.Paragraph>从今天的出勤、待办和已授权工作入口开始。</Typography.Paragraph><div className="dashboard-hero-metrics"><span><CalendarOutlined /> {dayjs().format('M 月 D 日 dddd')}</span><span><BellOutlined /> {notifications.unreadCount} 条未读消息</span></div><Space wrap><Button type="primary" className="dashboard-hero-action" onClick={() => window.dispatchEvent(new CustomEvent('trigger-flora', { detail: '帮我梳理今天的计划' }))}>与 AI 规划今天 <ArrowRightOutlined /></Button><Button icon={<BellOutlined />} onClick={() => window.dispatchEvent(new Event('open-notifications'))}>查看通知</Button></Space></div>
        <div className="dashboard-hero-art" aria-hidden="true"><HeroArtwork className="hero-artwork" /><LeafBlue className="hero-leaf leaf-blue" /><LeafPurple className="hero-leaf leaf-purple" /></div>
      </section>
      <CheckinCard canCheckin={canCheckin} status={checkinStatus} statusLoading={checkinStatusLoading} statusError={checkinStatusError} pending={checkinPending} result={checkinResult} onCheckin={checkin} onRetry={loadCheckinStatus} onOpenAttendance={() => navigate(canOpenAttendanceRecords ? '/attendance/records' : '/profile/attendance')} />
    </section>
    {error && <Alert showIcon type="error" message="个人摘要加载失败" description={error} action={<Button size="small" icon={<ReloadOutlined />} onClick={() => void reload()}>重试</Button>} />}
    <section className="today-workbench-grid">
      {canReadTodos && <TodoCard todos={todos} loading={todoLoading} error={todoError} onRetry={loadTodos} onOpen={() => navigate('/approvals?tab=todo')} />}
      <NotificationCard notifications={notifications} onOpen={openNotification} />
      <PersonalSnapshot dashboard={dashboard} loading={loading} userName={profileName} onOpenProfile={() => navigate('/profile')} />
      <QuickAccess entries={quickEntries} onOpen={(path) => navigate(path)} />
      <Card className="glass-card dashboard-card dashboard-ai-card" bordered={false}><div className="dashboard-card-heading"><FloraAgent state="reminder" size={40} className="dashboard-flora-icon" /><div><Typography.Text strong>Flora 今日建议</Typography.Text><Typography.Text type="secondary">基于当前工作台，帮你整理下一步。</Typography.Text></div></div><Button type="primary" block onClick={() => window.dispatchEvent(new CustomEvent('trigger-flora', { detail: '请根据今日人事工作台帮我安排工作优先级' }))}>与 AI 对话 <ArrowRightOutlined /></Button></Card>
    </section>
  </main>
}

function profileDisplayName(dashboard: Record<string, unknown> | null): string | null {
  const profile = dashboard?.profile
  if (!profile || typeof profile !== 'object') return null
  const personalInfo = (profile as { personalInfo?: unknown }).personalInfo
  if (!personalInfo || typeof personalInfo !== 'object') return null
  const name = (personalInfo as { name?: unknown }).name
  return typeof name === 'string' && name.trim() ? name.trim() : null
}

function CheckinCard({ canCheckin, status, statusLoading, statusError, pending, result, onCheckin, onRetry, onOpenAttendance }: { canCheckin: boolean; status: TodayCheckinStatus | null; statusLoading: boolean; statusError: string | null; pending: boolean; result: CheckinResult | null; onCheckin: () => Promise<void>; onRetry: () => Promise<void>; onOpenAttendance: () => void }) {
  const nextType = status?.nextAction === 'ON_DUTY' || status?.nextAction === 'OFF_DUTY' ? status.nextAction : null
  const canSubmit = Boolean(status?.checkRequired && nextType)
  const summary = statusError ?? checkinStatusDescription(status, result)
  return <Card className="glass-card checkin-status-card" bordered={false}><div className="dashboard-card-heading"><span className="dashboard-card-icon checkin"><ClockCircleOutlined /></span><div><Typography.Text strong>今日考勤</Typography.Text><Typography.Text type={statusError ? 'danger' : 'secondary'}>{summary}</Typography.Text></div></div><div className="checkin-timeline"><CheckinStep label="上班" time={status?.workStartTime} done={Boolean(status?.onDuty)} active={nextType === 'ON_DUTY'} /><span /><CheckinStep label="下班" time={status?.workEndTime} done={Boolean(status?.offDuty)} active={nextType === 'OFF_DUTY'} /></div><div className="checkin-card-footer">{canCheckin ? <Button type="primary" loading={pending || statusLoading} disabled={!canSubmit || Boolean(statusError)} onClick={() => void onCheckin()}>{checkinButtonLabel(status, statusLoading)}</Button> : <Typography.Text type="secondary">暂无本人打卡权限</Typography.Text>}{statusError && <Button type="link" onClick={() => void onRetry()}>重试</Button>}<Button type="link" onClick={onOpenAttendance}>我的考勤</Button></div></Card>
}

function CheckinStep({ label, time, done, active }: { label: string; time?: string | null; done: boolean; active: boolean }) { return <div className={done ? 'is-done' : active ? 'is-active' : ''}>{done ? <CheckCircleFilled /> : <i />}{label}{time && <span style={{ fontSize: '11px', opacity: 0.6, marginTop: '-4px' }}>{time.substring(0, 5)}</span>}</div> }

function TodoCard({ todos, loading, error, onRetry, onOpen }: { todos: AiTodoData | null; loading: boolean; error: string | null; onRetry: () => Promise<void>; onOpen: () => void }) {
  const approvals = arrayValue(todos ?? {}, 'approvals').map(asRecord).filter(Boolean) as Record<string, unknown>[]
  return <Card className="glass-card dashboard-card dashboard-todo-card" bordered={false} title="我的待办" extra={<Button type="link" onClick={onOpen}>全部待办</Button>}>{loading ? <Skeleton active paragraph={{ rows: 3 }} /> : error ? <Alert type="error" showIcon message="待办加载失败" action={<Button size="small" onClick={() => void onRetry()}>重试</Button>} /> : approvals.length ? <div className="today-todo-list">{approvals.slice(0, 3).map((item) => <button type="button" key={String(item.taskId)} onClick={onOpen}><span><AuditOutlined /></span><div><strong>{stringValue(item, 'title') ?? '待处理审批'}</strong><small>{stringValue(item, 'processType') ?? '审批'} · {formatTime(stringValue(item, 'dueTime'))}</small></div><ArrowRightOutlined /></button>)}</div> : <FloworaEmptyState title="暂无待处理审批" />}</Card>
}

function NotificationCard({ notifications, onOpen }: { notifications: ReturnType<typeof useNotifications>; onOpen: (item: NotificationMessage) => Promise<void> }) { return <Card className="glass-card dashboard-card dashboard-notice-card" bordered={false} title="最新通知" extra={<Button type="link" onClick={() => window.dispatchEvent(new Event('open-notifications'))}>通知中心</Button>}>{notifications.loading ? <Skeleton active paragraph={{ rows: 3 }} /> : notifications.error ? <Alert type="error" showIcon message="通知加载失败" action={<Button size="small" onClick={() => void notifications.reload()}>重试</Button>} /> : notifications.messages.length ? <div className="today-notice-list">{notifications.messages.slice(0, 3).map((item) => <button type="button" key={item.id} onClick={() => void onOpen(item)}><span className={item.readStatus === 'UNREAD' ? 'is-unread' : ''} /><div><strong>{item.title}</strong><small>{item.priority === 'HIGH' ? '高优先级' : item.businessType || '系统消息'}</small></div><ArrowRightOutlined /></button>)}</div> : <FloworaEmptyState title="暂无通知" />}</Card> }

function PersonalSnapshot({ dashboard, loading, userName, onOpenProfile }: { dashboard: Record<string, unknown> | null; loading: boolean; userName: string; onOpenProfile: () => void }) { const attendance = asRecord(dashboard?.attendance); const payslips = arrayValue(dashboard ?? {}, 'payslips'); return <Card className="glass-card dashboard-card dashboard-snapshot-card" bordered={false} title="本人摘要" extra={<Button type="link" onClick={onOpenProfile}>个人中心</Button>}>{loading ? <Skeleton active paragraph={{ rows: 3 }} /> : <div className="snapshot-list"><div><span><UserOutlined /></span><p><strong>{userName}</strong><small>个人档案</small></p></div><div><span><CalendarOutlined /></span><p><strong>{arrayValue(attendance ?? {}, 'records').length} 条</strong><small>{stringValue(attendance, 'month') ?? '本月'}考勤记录</small></p></div><div><span><WalletOutlined /></span><p><strong>{payslips.length} 份</strong><small>可查看工资条</small></p></div></div>}</Card> }

function QuickAccess({ entries, onOpen }: { entries: PermissionMenu[]; onOpen: (path: string) => void }) { return <Card className="glass-card dashboard-card dashboard-quick-card" bordered={false} title="快捷工作台">{entries.length ? <div className="dashboard-quick-list">{entries.map((entry) => <button type="button" key={entry.id} onClick={() => entry.path && onOpen(entry.path)}><span>{menuIcon(entry.path)}</span><strong>{entry.name}</strong></button>)}</div> : <FloworaEmptyState title="暂无可用工作入口" />}</Card> }

function menuIcon(path: string | null) { if (path?.startsWith('/attendance')) return <CalendarOutlined />; if (path?.startsWith('/approvals')) return <AuditOutlined />; if (path?.startsWith('/organization')) return <TeamOutlined />; if (path?.startsWith('/salary')) return <WalletOutlined />; if (path?.startsWith('/hr')) return <FileTextOutlined />; return <AppstoreOutlined /> }
function asRecord(value: unknown): Record<string, unknown> | undefined { return value && typeof value === 'object' && !Array.isArray(value) ? value as Record<string, unknown> : undefined }
function arrayValue(value: Record<string, unknown>, key: string): unknown[] { return Array.isArray(value[key]) ? value[key] : [] }
function stringValue(value: Record<string, unknown> | undefined, key: string): string | undefined { const item = value?.[key]; return typeof item === 'string' || typeof item === 'number' ? String(item) : undefined }
function flattenMenus(menus: PermissionMenu[]): PermissionMenu[] { return menus.flatMap((menu) => [...(menu.path ? [menu] : []), ...flattenMenus(menu.children)]) }
function flattenPaths(menus: PermissionMenu[]): string[] { return flattenMenus(menus).flatMap((menu) => menu.path ? [menu.path] : []) }
function formatTime(value?: string): string { return value ? dayjs(value).format('MM-DD HH:mm') : '等待处理' }
function checkinButtonLabel(status: TodayCheckinStatus | null, loading: boolean): string {
  if (loading) return '读取今日打卡状态'
  if (!status) return '打卡暂不可用'
  if (!status.checkRequired) return status.reason === 'FIELD' ? '今日外勤，无需打卡' : '今日无需打卡'
  if (status.nextAction === 'ON_DUTY') return '上班打卡'
  if (status.nextAction === 'OFF_DUTY') return '下班打卡'
  return '今日打卡已完成'
}
function checkinStatusDescription(status: TodayCheckinStatus | null, result: CheckinResult | null): string {
  if (!status) return '正在读取今日打卡状态'
  if (!status.checkRequired) return status.reason === 'FIELD' ? '当前为外勤考勤，无需上班和下班打卡。' : '今天不是工作日，无需打卡。'
  if (result?.checkRequired) {
    const statusText = result.status === 'ABNORMAL' && result.reason
      ? `异常（${attendanceAbnormalReasonLabel(result.reason)}）`
      : attendanceRecordStatusLabel(result.status)
    return `最近打卡：${statusText}，时间：${formatCheckinTime(result.checkTime)}`
  }
  if (status.nextAction === 'ON_DUTY') return `${status.workDate} 尚未上班打卡。`
  if (status.nextAction === 'OFF_DUTY') return `上班 ${formatCheckinTime(status.onDuty?.checkTime)}，请在下班时完成打卡。`
  return `上班 ${formatCheckinTime(status.onDuty?.checkTime)} · 下班 ${formatCheckinTime(status.offDuty?.checkTime)}`
}
function formatCheckinTime(value?: string): string {
  if (!value) return '--'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', hour12: false })
}
const deviceStorageKey = 'flowora-attendance-device-id'
function browserDeviceId(): string { const existing = localStorage.getItem(deviceStorageKey); if (existing) return existing; const value = crypto.randomUUID(); localStorage.setItem(deviceStorageKey, value); return value }
function currentPosition(): Promise<GeolocationPosition> { if (!navigator.geolocation) return Promise.reject(new Error('当前浏览器不支持定位，无法完成上班打卡')); return new Promise((resolve, reject) => navigator.geolocation.getCurrentPosition(resolve, (error) => { if (error.code === error.PERMISSION_DENIED) reject(new Error('请允许浏览器定位后再打卡')); else if (error.code === error.TIMEOUT) reject(new Error('定位超时，请重试')); else reject(new Error('暂时无法获取当前位置，请重试')) }, { enableHighAccuracy: true, timeout: 10_000, maximumAge: 0 })) }
