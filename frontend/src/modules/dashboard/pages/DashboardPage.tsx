import { ArrowRightOutlined, BellOutlined, BulbOutlined, ClockCircleOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Empty, Skeleton, Space, Tag, Typography, message } from 'antd'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { profilePaths } from '../../../app/routePaths'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main.svg?react'
import LeafBlue from '../../../assets/illustrations/elements/leaf-variants/leaf-blue.svg?react'
import LeafPurple from '../../../assets/illustrations/elements/leaf-variants/leaf-purple.svg?react'
import { useAuthStore } from '../../auth/store'
import { useNotifications } from '../../notification/hooks/useNotifications'
import { profileApi } from '../../profile/api'
import { attendanceApi, AttendanceApiError } from '../../attendance/api/attendanceApi'
import type { CheckinResult, TodayCheckinStatus } from '../../attendance/types/attendance'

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
  const notifications = useNotifications(true)
  const canOpenProfile = useMemo(() => flattenPaths(menus).some((path) => path === '/profile' || path.startsWith('/profile/')), [menus])
  const canCheckin = permissions.includes('att:record:checkin')

  const reload = useCallback(async () => {
    setLoading(true)
    setError(null)
    try { setDashboard(await profileApi.dashboard()) } catch (error) { setError(error instanceof Error ? error.message : '个人摘要加载失败') } finally { setLoading(false) }
  }, [])

  useEffect(() => { void reload() }, [reload])

  const loadCheckinStatus = useCallback(async () => {
    if (!canCheckin) return
    setCheckinStatusLoading(true)
    setCheckinStatusError(null)
    try { setCheckinStatus(await attendanceApi.todayCheckinStatus()) } catch (error) {
      setCheckinStatus(null)
      setCheckinStatusError(error instanceof Error ? error.message : '今日打卡状态加载失败')
    } finally { setCheckinStatusLoading(false) }
  }, [canCheckin])

  useEffect(() => {
    if (!canCheckin) return
    void loadCheckinStatus()
    let timer = 0
    const scheduleNextDay = () => {
      const now = new Date()
      const next = new Date(now)
      next.setHours(24, 0, 1, 0)
      timer = window.setTimeout(() => { setCheckinResult(null); void loadCheckinStatus(); scheduleNextDay() }, next.getTime() - now.getTime())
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
      const result = await attendanceApi.checkin({
        checkType,
        deviceId: browserDeviceId(),
        longitude: position.coords.longitude,
        latitude: position.coords.latitude,
      })
      setCheckinResult(result)
      message.success(result.reason || `${checkType === 'OFF_DUTY' ? '下班' : '上班'}打卡已提交`)
      await Promise.all([reload(), loadCheckinStatus()])
    } catch (error) {
      const display = error instanceof AttendanceApiError ? error.message : error instanceof Error ? error.message : '打卡失败'
      message.error(display)
    } finally {
      setCheckinPending(false)
    }
  }

  return <main className="dashboard-page" aria-label="今日人事工作台">
    <section className="dashboard-hero glass-card">
      <div className="dashboard-hero-copy">
        <span className="dashboard-kicker"><BulbOutlined /> FLOWORA TODAY</span>
        <Typography.Title level={1}>你好，{user?.realName ?? user?.employeeNo ?? '同事'}</Typography.Title>
        <Typography.Paragraph>从你的个人摘要、通知和已授权入口开始今天的工作。</Typography.Paragraph>
        <Space wrap>
          <Button type="primary" className="dashboard-hero-action" onClick={() => window.dispatchEvent(new CustomEvent('trigger-flora', { detail: '帮我梳理今天的计划' }))}>与 AI 聊聊今天的计划 <ArrowRightOutlined /></Button>
          {canCheckin && <Button icon={<ClockCircleOutlined />} loading={checkinPending || checkinStatusLoading} disabled={!canSubmitCheckin(checkinStatus) || Boolean(checkinStatusError)} onClick={() => void checkin()}>{checkinButtonLabel(checkinStatus, checkinStatusLoading)}</Button>}
          <Button icon={<BellOutlined />} onClick={() => window.dispatchEvent(new Event('open-notifications'))}>查看通知</Button>
        </Space>
        {canCheckin && <div><Typography.Text type={checkinStatusError ? 'danger' : 'secondary'}>{checkinStatusError ?? checkinStatusDescription(checkinStatus, checkinResult)}</Typography.Text>{checkinStatusError && <Button type="link" size="small" onClick={() => void loadCheckinStatus()}>重试</Button>}</div>}
      </div>
      <div className="dashboard-hero-art" aria-hidden="true"><HeroArtwork className="hero-artwork" /><LeafBlue className="hero-leaf leaf-blue" /><LeafPurple className="hero-leaf leaf-purple" /></div>
    </section>
    {error && <Alert showIcon type="error" message="个人摘要加载失败" description={error} action={<Button size="small" icon={<ReloadOutlined />} onClick={() => void reload()}>重试</Button>} />}
    <section className="dashboard-grid dashboard-real-grid" aria-label="真实数据摘要">
      <DashboardDataCard title="个人档案" loading={loading} data={asRecord(dashboard?.profile)} fallback="暂无可展示的档案摘要" action={canOpenProfile ? <Button type="link" onClick={() => navigate(profilePaths.info)}>查看资料</Button> : undefined}>
        {(value) => { const profile = asRecord(value); return <Space direction="vertical" size={4}><Typography.Text strong>{stringValue(asRecord(profile?.personalInfo), 'name') ?? user?.realName ?? '--'}</Typography.Text><Typography.Text type="secondary">工号：{stringValue(profile, 'employeeNo') ?? '--'}</Typography.Text><Typography.Text type="secondary">入职日期：{stringValue(profile, 'hireDate') ?? '--'}</Typography.Text></Space> }}
      </DashboardDataCard>
      <DashboardDataCard title="本月考勤" loading={loading} data={asRecord(dashboard?.attendance)} fallback="考勤摘要暂不可用" action={canOpenProfile ? <Button type="link" onClick={() => navigate(profilePaths.attendance)}>查看考勤</Button> : undefined}>
        {(value) => { const attendance = asRecord(value); return <Space direction="vertical" size={4}><Typography.Text strong>{stringValue(attendance, 'month') ?? '--'}</Typography.Text><Typography.Text type="secondary">本月记录：{attendance ? arrayValue(attendance, 'records').length : 0} 条</Typography.Text><Typography.Text type="secondary">假期余额：{attendance ? arrayValue(attendance, 'leaveBalances').length : 0} 类</Typography.Text></Space> }}
      </DashboardDataCard>
      <DashboardDataCard title="我的工资条" loading={loading} data={dashboard?.payslips} fallback="暂无可查看工资条" action={canOpenProfile ? <Button type="link" onClick={() => navigate(profilePaths.payslips)}>查看工资条</Button> : undefined}>
        {(payslips) => <Space direction="vertical" size={4}><Typography.Text strong>本年可查看：{Array.isArray(payslips) ? payslips.length : 0} 份</Typography.Text><Typography.Text type="secondary">明细与金额需在个人中心完成二次验证后查看。</Typography.Text></Space>}
      </DashboardDataCard>
      <Card className="glass-card dashboard-card" bordered={false} title="通知摘要" extra={<Button type="link" onClick={() => window.dispatchEvent(new Event('open-notifications'))}>查看全部</Button>}>
        {notifications.loading ? <Skeleton active paragraph={{ rows: 3 }} /> : notifications.error ? <Alert type="error" showIcon message="通知加载失败" action={<Button size="small" onClick={() => void notifications.reload()}>重试</Button>} /> : notifications.messages.length ? <div className="dashboard-notification-list">{notifications.messages.slice(0, 3).map((item) => <div key={item.id}><Typography.Text strong={item.readStatus === 'UNREAD'}>{item.title}</Typography.Text>{item.readStatus === 'UNREAD' && <Tag color="processing">未读</Tag>}</div>)}</div> : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无通知" />}
      </Card>
    </section>
  </main>
}

function DashboardDataCard({ title, loading, data, fallback, action, children }: { title: string; loading: boolean; data: unknown; fallback: string; action?: React.ReactNode; children: (data: Record<string, unknown> | unknown[]) => React.ReactNode }) {
  const isPresent = Array.isArray(data) ? data.length > 0 : Boolean(data && typeof data === 'object')
  return <Card className="glass-card dashboard-card" bordered={false} title={title} extra={action}>{loading ? <Skeleton active paragraph={{ rows: 3 }} /> : isPresent ? children(data as Record<string, unknown> | unknown[]) : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={fallback} />}</Card>
}

function asRecord(value: unknown): Record<string, unknown> | undefined { return value && typeof value === 'object' && !Array.isArray(value) ? value as Record<string, unknown> : undefined }
function arrayValue(value: Record<string, unknown>, key: string): unknown[] { return Array.isArray(value[key]) ? value[key] : [] }
function stringValue(value: Record<string, unknown> | undefined, key: string): string | undefined { const item = value?.[key]; return typeof item === 'string' || typeof item === 'number' ? String(item) : undefined }
function flattenPaths(menus: ReturnType<typeof useAuthStore.getState>['menus']): string[] { return menus.flatMap((menu) => [...(menu.path ? [menu.path] : []), ...flattenPaths(menu.children)]) }

function canSubmitCheckin(status: TodayCheckinStatus | null): boolean {
  return Boolean(status?.checkRequired && (status.nextAction === 'ON_DUTY' || status.nextAction === 'OFF_DUTY'))
}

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
  if (result?.checkRequired) return `最近打卡：${result.status}，时间：${result.checkTime}`
  if (status.nextAction === 'ON_DUTY') return `${status.workDate} 尚未上班打卡。`
  if (status.nextAction === 'OFF_DUTY') return `上班打卡：${formatCheckinTime(status.onDuty?.checkTime)}，请在下班时完成打卡。`
  return `上班 ${formatCheckinTime(status.onDuty?.checkTime)} · 下班 ${formatCheckinTime(status.offDuty?.checkTime)}`
}

function formatCheckinTime(value?: string): string {
  if (!value) return '--'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', hour12: false })
}

const deviceStorageKey = 'flowora-attendance-device-id'

function browserDeviceId(): string {
  const existing = localStorage.getItem(deviceStorageKey)
  if (existing) return existing
  const value = crypto.randomUUID()
  localStorage.setItem(deviceStorageKey, value)
  return value
}

function currentPosition(): Promise<GeolocationPosition> {
  if (!navigator.geolocation) return Promise.reject(new Error('当前浏览器不支持定位，无法完成打卡'))
  return new Promise((resolve, reject) => navigator.geolocation.getCurrentPosition(resolve, (error) => {
    if (error.code === error.PERMISSION_DENIED) reject(new Error('请允许浏览器定位后再打卡'))
    else if (error.code === error.TIMEOUT) reject(new Error('定位超时，请重试'))
    else reject(new Error('暂时无法获取当前位置，请重试'))
  }, { enableHighAccuracy: true, timeout: 10_000, maximumAge: 0 }))
}
