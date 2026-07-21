import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import {
  CalendarOutlined,
  EditOutlined,
  FileAddOutlined,
  FileTextOutlined,
  FieldTimeOutlined,
  LeftOutlined,
  LockOutlined,
  ReloadOutlined,
  SafetyCertificateOutlined,
  MobileOutlined,
  RedoOutlined,
  UserDeleteOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import { Alert, Breadcrumb, Button, Calendar, Card, Descriptions, Drawer, Form, Input, List, Modal, Segmented, Skeleton, Space, Table, Tag, Tooltip, Typography, message } from 'antd'
import type { TableColumnsType } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { ApiError } from '../../../shared/http/client'
import { useAuthStore } from '../../auth/store'
import { profileApi } from '../api'
import { aiApi } from '../../ai/api'
import { approvalApi } from '../../approval/api'
import type { ProcessInstance } from '../../approval/types'
import { transferApi } from '../../transfer/api'
import type { ResignationIntent } from '../../transfer/types'
import { createRequestGate } from '../requestGate'
import type { AttendanceData, AttendanceRecord, EditableProfile, LoginLog, MonthlyAttendanceSummary, Payslip, PayslipDetail, Preference, ProfileData } from '../types'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main3.svg?react'

type ProfileView = 'home' | 'info' | 'attendance' | 'payslips' | 'security' | 'applications'

const editableFields: Array<keyof EditableProfile> = ['email', 'currentAddress', 'birthday', 'emergencyContact', 'emergencyPhone']

function getView(pathname: string): ProfileView {
  if (pathname.endsWith('/info')) return 'info'
  if (pathname.endsWith('/attendance')) return 'attendance'
  if (pathname.endsWith('/payslips')) return 'payslips'
  if (pathname.endsWith('/security')) return 'security'
  if (pathname.endsWith('/applications')) return 'applications'
  return 'home'
}

export default function ProfilePage() {
  const location = useLocation()
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const permissions = useAuthStore((state) => state.permissions)
  const menus = useAuthStore((state) => state.menus)
  const view = getView(location.pathname)
  const month = /^\d{4}-\d{2}$/.test(params.get('month') ?? '') ? params.get('month')! : dayjs().format('YYYY-MM')
  const year = Number(params.get('year')) || dayjs().year()
  const [profile, setProfile] = useState<ProfileData | null>(null)
  const [dashboard, setDashboard] = useState<Record<string, unknown> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [editing, setEditing] = useState(false)
  const [aiPrefill, setAiPrefill] = useState<EditableProfile | null>(null)
  const [attendance, setAttendance] = useState<AttendanceData | null>(null)
  const [attendanceLoading, setAttendanceLoading] = useState(false)
  const [payslips, setPayslips] = useState<Payslip[] | null>(null)
  const [payslipsLoading, setPayslipsLoading] = useState(false)
  const [logs, setLogs] = useState<LoginLog[] | null>(null)
  const [selectedPayslip, setSelectedPayslip] = useState<Payslip | null>(null)
  const [payslipDetail, setPayslipDetail] = useState<PayslipDetail | null>(null)
  const [verifying, setVerifying] = useState(false)
  const [preference, setPreference] = useState<Preference>({})
  const attendanceRequests = useRef(createRequestGate())
  const payslipRequests = useRef(createRequestGate())
  const [attendanceError, setAttendanceError] = useState<string | null>(null)
  const [payslipError, setPayslipError] = useState<string | null>(null)

  const reloadBase = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const [nextDashboard, nextProfile] = await Promise.all([profileApi.dashboard(), profileApi.me()])
      setDashboard(nextDashboard)
      setProfile(nextProfile)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : '个人中心加载失败')
    } finally {
      setLoading(false)
    }
  }, [])

  const updateQuery = useCallback((updates: Record<string, string | undefined>) => {
    const next = new URLSearchParams(params)
    Object.entries(updates).forEach(([key, value]) => value ? next.set(key, value) : next.delete(key))
    setParams(next, { replace: true })
  }, [params, setParams])

  useEffect(() => { void reloadBase() }, [reloadBase])
  useEffect(() => {
    const token = (location.state as { aiPrefillToken?: string } | null)?.aiPrefillToken
    if (!token) return
    let cancelled = false
    void aiApi.consumePrefill(token).then((prefill) => {
      if (cancelled || prefill.actionType !== 'PROFILE_EDIT') return
      const values = Object.fromEntries(editableFields.filter((field) => typeof prefill.payload[field] === 'string').map((field) => [field, prefill.payload[field]])) as EditableProfile
      setAiPrefill(values)
      setEditing(true)
      message.info('已载入 AI 资料草稿，请核对后保存')
    }).catch((cause) => { if (!cancelled) showRequestError(cause) }).finally(() => {
      if (!cancelled) navigate(location.pathname, { replace: true, state: null })
    })
    return () => { cancelled = true }
  }, [location.pathname, location.state, navigate])
  useEffect(() => {
    if (view !== 'attendance') return
    const request = attendanceRequests.current.next()
    setAttendance(null)
    setAttendanceError(null)
    setAttendanceLoading(true)
    profileApi.attendance(month).then((data) => { if (attendanceRequests.current.isCurrent(request)) setAttendance(data) }).catch((cause) => { if (attendanceRequests.current.isCurrent(request)) setAttendanceError(readRequestError(cause)) }).finally(() => { if (attendanceRequests.current.isCurrent(request)) setAttendanceLoading(false) })
  }, [month, view])
  useEffect(() => {
    if (view !== 'payslips') return
    const request = payslipRequests.current.next()
    setPayslips(null)
    setPayslipError(null)
    setPayslipsLoading(true)
    profileApi.payslips(year).then((data) => { if (payslipRequests.current.isCurrent(request)) setPayslips(data) }).catch((cause) => { if (payslipRequests.current.isCurrent(request)) setPayslipError(readRequestError(cause)) }).finally(() => { if (payslipRequests.current.isCurrent(request)) setPayslipsLoading(false) })
  }, [view, year])
  useEffect(() => {
    if (view !== 'security' || !permissions.includes('profile:security:manage')) return
    profileApi.loginLogs().then(setLogs).catch(showRequestError)
  }, [permissions, view])

  if (loading) return <main className="profile-page"><Skeleton active paragraph={{ rows: 12 }} /></main>
  if (error) return <main className="profile-page"><Alert type="error" showIcon message="个人中心加载失败" description={error} action={<Button size="small" icon={<ReloadOutlined />} onClick={() => void reloadBase()}>重试</Button>} /></main>
  if (!profile) return <main className="profile-page"><FloworaEmptyState variant="data" title="未关联员工档案，请联系 HR 完成员工档案关联。" /></main>

  const canEdit = permissions.includes('profile:me:update')
  const title = view === 'home' ? '个人中心' : ({ info: '我的档案', attendance: '我的考勤', applications: '我的申请', payslips: '我的工资条', security: '账号安全' } as const)[view]
  return <main className="profile-page" aria-label={title}>
    {view === 'home' ? <ProfileHome profile={profile} dashboard={dashboard} canEdit={canEdit} canAttendance={permissions.includes('profile:attendance:view')} canPayslips={permissions.includes('profile:payslip:view')} canSecurity={permissions.includes('profile:security:manage') || canEdit} onEdit={() => setEditing(true)} onOpen={(target) => navigate(`/profile/${target}`)} /> : <>
      <Breadcrumb items={[{ title: '个人中心', onClick: () => navigate('/profile') }, { title }]} />
      <section className="profile-subpage-header glass-card"><div><Typography.Text className="profile-kicker">MY WORKSPACE</Typography.Text><Typography.Title level={2}>{title}</Typography.Title><Typography.Text type="secondary">仅展示当前账号有权限访问的本人数据。</Typography.Text></div><Button icon={<LeftOutlined />} onClick={() => navigate('/profile')}>返回个人中心</Button></section>
      {view === 'info' && <ProfileInfo profile={profile} canEdit={canEdit} onEdit={() => setEditing(true)} />}
      {view === 'attendance' && <AttendanceWorkspace data={attendance} loading={attendanceLoading} error={attendanceError} month={month} onMonthChange={(next) => updateQuery({ month: next })} />}
      {view === 'applications' && <ApplicationsWorkspace permissions={permissions} canOpenResignationIntents={canAccessMenu('/me/resignation-intents', menus)} onNavigate={navigate} />}
      {view === 'payslips' && <PayslipWorkspace payslips={payslips} loading={payslipsLoading} error={payslipError} year={year} onYearChange={(next) => updateQuery({ year: String(next) })} onSelect={setSelectedPayslip} />}
      {view === 'security' && <SecurityWorkspace canReadLogs={permissions.includes('profile:security:manage')} logs={logs} preference={preference} onPreferenceChange={setPreference} />}
    </>}
    <EditableProfileDrawer open={editing} profile={profile} prefill={aiPrefill} onClose={() => { setEditing(false); setAiPrefill(null) }} onSaved={() => { setEditing(false); setAiPrefill(null); void reloadBase() }} onConflict={() => { setEditing(false); void reloadBase() }} />
    <SecondFactorModal payslip={selectedPayslip} open={Boolean(selectedPayslip && !payslipDetail)} loading={verifying} onCancel={() => setSelectedPayslip(null)} onVerify={async (password) => {
      if (!selectedPayslip) return
      setVerifying(true)
      try { const ticket = await profileApi.secondFactor(selectedPayslip.id, password); setPayslipDetail(await profileApi.payslip(selectedPayslip.id, ticket)) } catch (cause) { showRequestError(cause) } finally { setVerifying(false) }
    }} />
    <PayslipDetailModal detail={payslipDetail} onClose={() => { setPayslipDetail(null); setSelectedPayslip(null) }} />
  </main>
}

function ProfileHome({ profile, dashboard, canEdit, canAttendance, canPayslips, canSecurity, onEdit, onOpen }: { profile: ProfileData; dashboard: Record<string, unknown> | null; canEdit: boolean; canAttendance: boolean; canPayslips: boolean; canSecurity: boolean; onEdit: () => void; onOpen: (target: 'info' | 'attendance' | 'applications' | 'payslips' | 'security') => void }) {
  const degraded = Array.isArray(dashboard?.degradedCards) ? dashboard.degradedCards.join('、') : ''
  const cards = [
    { key: 'info', title: '我的档案', description: `${profile.employeeNo ?? '--'} · ${profile.workInfo?.jobLevel ?? '岗位信息待同步'}`, icon: <EditOutlined />, enabled: true },
    { key: 'attendance', title: '我的考勤', description: '查看月度打卡、异常与假期余额', icon: <CalendarOutlined />, enabled: canAttendance },
    { key: 'applications', title: '我的申请', description: '请假、加班、补卡、离职意向与审批追踪', icon: <FileTextOutlined />, enabled: true },
    { key: 'payslips', title: '我的工资条', description: '安全查看本人已发布工资条', icon: <WalletOutlined />, enabled: canPayslips },
    { key: 'security', title: '账号安全', description: '登录日志与个人偏好设置', icon: <SafetyCertificateOutlined />, enabled: canSecurity },
  ] as const
  return <>
    <section className="profile-home-hero glass-card"><div className="profile-home-hero-copy"><Typography.Text className="profile-kicker">MY WORKSPACE</Typography.Text><Typography.Title level={1}>{profile.personalInfo?.name ?? profile.employeeNo ?? '我的档案'}</Typography.Title><Typography.Text type="secondary">{profile.workInfo?.workLocation ?? '工作地点待同步'} · 入职 {formatDate(profile.hireDate)}</Typography.Text><Space className="profile-home-hero-actions">{canEdit && <Button icon={<EditOutlined />} onClick={onEdit}>编辑资料</Button>}<Tag color={accountStatusColor(profile.accountStatus)}>{accountStatusLabel(profile.accountStatus)}</Tag></Space></div><div className="profile-home-hero-art" aria-hidden="true"><HeroArtwork /></div></section>
    {degraded && <Alert showIcon type="info" message="部分个人摘要暂不可用" description={`暂不可用区域：${degraded}`} />}
    <section className="profile-entry-list">{cards.filter((item) => item.enabled).map((item) => <button className="profile-entry-card" type="button" key={item.key} onClick={() => onOpen(item.key)}><span className="profile-entry-icon">{item.icon}</span><span><strong>{item.title}</strong><small>{item.description}</small></span><span aria-hidden="true">›</span></button>)}</section>
  </>
}

function ProfileInfo({ profile, canEdit, onEdit }: { profile: ProfileData; canEdit: boolean; onEdit: () => void }) {
  const info = profile.personalInfo
  return <Card className="workspace-card" title="档案信息" extra={canEdit ? <Button icon={<EditOutlined />} onClick={onEdit}>编辑开放信息</Button> : null}><Descriptions column={{ xs: 1, md: 2 }} items={[{ key: 'name', label: '姓名', children: info?.name ?? '--' }, { key: 'number', label: '工号', children: profile.employeeNo ?? '--' }, { key: 'email', label: '邮箱', children: info?.email ?? '--' }, { key: 'phone', label: '联系电话', children: info?.phone ?? '--' }, { key: 'address', label: '现居住地址', children: info?.currentAddress ?? '--' }, { key: 'contact', label: '紧急联系人', children: info?.emergencyContact ?? '--' }, { key: 'contactPhone', label: '紧急联系电话', children: info?.emergencyPhone ?? '--' }, { key: 'birthday', label: '生日', children: formatDate(info?.birthday) }]} /></Card>
}

function AttendanceWorkspace({ data, loading, error, month, onMonthChange }: { data: AttendanceData | null; loading: boolean; error: string | null; month: string; onMonthChange: (month: string) => void }) {
  const recordsByDate = useMemo(() => (data?.records ?? []).reduce<Map<string, AttendanceRecord[]>>((result, record) => {
    const dayRecords = result.get(record.workDate) ?? []
    dayRecords.push(record)
    result.set(record.workDate, dayRecords)
    return result
  }, new Map()), [data])
  const [selectedDate, setSelectedDate] = useState(() => {
    const panelMonth = dayjs(`${month}-01`)
    return panelMonth.date(Math.min(dayjs().date(), panelMonth.daysInMonth()))
  })
  useEffect(() => {
    setSelectedDate((current) => {
      const panelMonth = dayjs(`${month}-01`)
      return panelMonth.date(Math.min(current.date(), panelMonth.daysInMonth()))
    })
  }, [month])
  const selectedRecords = useMemo(() => (data?.records ?? []).filter((record) => record.workDate === selectedDate.format('YYYY-MM-DD')), [data, selectedDate])
  const columns: TableColumnsType<AttendanceRecord> = [{ title: '日期', dataIndex: 'workDate', render: formatDate }, { title: '类型', dataIndex: 'checkType', render: attendanceCheckTypeLabel }, { title: '打卡时间', dataIndex: 'checkTime', render: (value) => value ? dayjs(value).format('MM-DD HH:mm') : '--' }, { title: '状态', dataIndex: 'status', render: (value) => <Tag color={attendanceStatusColor(value)}>{attendanceStatusLabel(value)}</Tag> }, { title: '异常原因', dataIndex: 'abnormalReason', ellipsis: true, render: attendanceAbnormalReasonLabel }]
  if (loading) return <Skeleton active paragraph={{ rows: 9 }} />
  if (error) return <Alert type="error" showIcon message="考勤加载失败" description={error} />
  if (!data) return <FloworaEmptyState variant="data" title="暂无考勤数据" />
  return <section className="profile-workspace-grid"><MonthlyAttendanceSummaryCard summary={data.monthlySummary} /><Card className="workspace-card" title={`${month} 打卡概览`}><Calendar fullscreen={false} mode="month" value={selectedDate} onPanelChange={(value, mode) => { if (mode === 'month') onMonthChange(value.format('YYYY-MM')) }} onSelect={(value, info) => { if (info.source !== 'date') return; setSelectedDate(value); if (value.format('YYYY-MM') !== month) onMonthChange(value.format('YYYY-MM')) }} fullCellRender={(date: Dayjs, info) => { const records = recordsByDate.get(date.format('YYYY-MM-DD')); return info.type === 'date' && records?.length ? <Tooltip title={<AttendanceTooltip records={records} />} mouseEnterDelay={0.12}>{info.originNode}</Tooltip> : info.originNode }} /></Card><Card className="workspace-card" title="假期余额">{data.leaveBalances.length ? <Descriptions column={1} items={data.leaveBalances.map((item) => ({ key: item.leaveType, label: leaveTypeLabel(item.leaveType), children: `${item.remainingHours ?? '--'} 小时` }))} /> : <FloworaEmptyState variant="data" title="暂无假期余额" />}</Card><Card className="workspace-card profile-workspace-wide" title={`${selectedDate.format('M月D日')} 打卡记录`}><Table rowKey="id" columns={columns} dataSource={selectedRecords} pagination={false} locale={{ emptyText: <FloworaEmptyState variant="data" title="当天暂无打卡记录" /> }} scroll={{ x: 760 }} /></Card></section>
}

function MonthlyAttendanceSummaryCard({ summary }: { summary: MonthlyAttendanceSummary | null }) {
  if (!summary) return <Card className="workspace-card profile-workspace-wide profile-monthly-attendance-summary" title="本月考勤月报"><FloworaEmptyState variant="data" title="暂无本月月报" /></Card>
  return <Card className="workspace-card profile-workspace-wide profile-monthly-attendance-summary" title="本月考勤月报"><Descriptions column={{ xs: 1, sm: 2, lg: 4 }} items={[
    { key: 'scheduled', label: '应出勤', children: `${summary.scheduledWorkDays ?? '--'} 天` },
    { key: 'actual', label: '实际出勤', children: `${summary.actualWorkDays ?? '--'} 天` },
    { key: 'late', label: '迟到', children: `${summary.lateCount ?? 0} 次 / ${summary.lateMinutes ?? 0} 分钟` },
    { key: 'early', label: '早退', children: `${summary.earlyLeaveCount ?? 0} 次 / ${summary.earlyLeaveMinutes ?? 0} 分钟` },
    { key: 'leave', label: '请假', children: `${summary.leaveDays ?? '--'} 天` },
    { key: 'overtime', label: '加班', children: `${summary.overtimeHours ?? '--'} 小时` },
    { key: 'absence', label: '缺勤', children: `${summary.absenceDays ?? '--'} 天` },
    { key: 'compTime', label: '调休', children: `${summary.compTimeHours ?? '--'} 小时` },
    { key: 'status', label: '月报状态', children: <Tag color={monthlySummaryStatusColor(summary.status)}>{monthlySummaryStatusLabel(summary.status)}</Tag> },
  ]} /></Card>
}

function ApplicationsWorkspace({ permissions, canOpenResignationIntents, onNavigate }: { permissions: string[]; canOpenResignationIntents: boolean; onNavigate: (path: string) => void }) {
  const canViewApprovals = permissions.includes('process:instance:view')
  const [applications, setApplications] = useState<ProcessInstance[] | null>(null)
  const [approvalError, setApprovalError] = useState<string | null>(null)
  const [intents, setIntents] = useState<ResignationIntent[] | null>(null)
  const [intentError, setIntentError] = useState<string | null>(null)

  useEffect(() => {
    if (!canViewApprovals) return
    let cancelled = false
    void approvalApi.mine(1, 5, {}).then((page) => { if (!cancelled) setApplications(page.records) }).catch((cause) => { if (!cancelled) setApprovalError(readRequestError(cause)) })
    return () => { cancelled = true }
  }, [canViewApprovals])
  useEffect(() => {
    if (!canOpenResignationIntents) return
    let cancelled = false
    void transferApi.myIntents(1).then((page) => { if (!cancelled) setIntents(page.records) }).catch((cause) => { if (!cancelled) setIntentError(readRequestError(cause)) })
    return () => { cancelled = true }
  }, [canOpenResignationIntents])

  const entries = [
    { key: 'leave', title: '请假申请', description: '填写请假时间、时长与事由', icon: <FileAddOutlined />, route: '/me/attendance/leaves/new', permission: 'att:leave:apply' },
    { key: 'overtime', title: '加班申请', description: '填写加班时段与调休方式', icon: <FieldTimeOutlined />, route: '/me/attendance/overtimes/new', permission: 'att:overtime:apply' },
    { key: 'repair', title: '补卡申请', description: '填写补卡时间和打卡类型', icon: <RedoOutlined />, route: '/me/attendance/repairs/new', permission: 'att:repair:apply' },
  ].filter((entry) => permissions.includes(entry.permission))
  if (canOpenResignationIntents) entries.push({ key: 'resignation', title: '离职意向', description: '提交、撤销并跟踪本人意向', icon: <UserDeleteOutlined />, route: '/me/resignation-intents', permission: '' })

  return <>
    <section className="profile-workspace-grid">
      <Card className="workspace-card profile-workspace-wide" title="新建申请" extra={canViewApprovals ? <Button type="link" onClick={() => onNavigate('/approvals?tab=mine')}>查看全部审批申请</Button> : null}>
        {entries.length ? <List grid={{ gutter: 12, xs: 1, sm: 2, xl: 4 }} dataSource={entries} renderItem={(entry) => <List.Item><Button block className="profile-application-entry" icon={entry.icon} onClick={() => onNavigate(entry.route)}><span><strong>{entry.title}</strong><small>{entry.description}</small></span></Button></List.Item>} /> : <FloworaEmptyState variant="data" title="当前账号没有可发起的申请权限" />}
      </Card>
      <Card className="workspace-card" title="审批申请摘要" extra={canViewApprovals ? <Button type="link" onClick={() => onNavigate('/approvals?tab=mine')}>审批中心</Button> : null}>
        {!canViewApprovals ? <Alert type="info" showIcon message="暂无审批申请查看权限" /> : approvalError ? <Alert type="error" showIcon message="审批申请摘要加载失败" description={approvalError} /> : applications === null ? <Skeleton active paragraph={{ rows: 3 }} /> : !applications.length ? <FloworaEmptyState variant="records" title="暂无本人审批申请" /> : <List size="small" dataSource={applications} renderItem={(item) => <List.Item><List.Item.Meta title={item.title} description={`${processTypeLabel(item.processType)} · ${formatDateTime(item.submittedAt)}`} /><Tag color={processStatusColor(item.status)}>{processStatusLabel(item.status)}</Tag></List.Item>} />}
      </Card>
      <Card className="workspace-card" title="离职意向摘要" extra={canOpenResignationIntents ? <Button type="link" onClick={() => onNavigate('/me/resignation-intents')}>查看全部</Button> : null}>
        {!canOpenResignationIntents ? <Alert type="info" showIcon message="当前菜单未开放离职意向" /> : intentError ? <Alert type="error" showIcon message="离职意向加载失败" description={intentError} /> : intents === null ? <Skeleton active paragraph={{ rows: 3 }} /> : !intents.length ? <FloworaEmptyState variant="records" title="暂无离职意向" /> : <List size="small" dataSource={intents} renderItem={(item) => <List.Item><List.Item.Meta title={item.intentNo} description={item.relatedProcessId ? `已关联流程：${item.relatedProcessId}` : '等待 HR 处理'} /><Tag>{item.statusDesc}</Tag></List.Item>} />}
      </Card>
    </section>
  </>
}

function AttendanceTooltip({ records }: { records: AttendanceRecord[] }) {
  return <div className="attendance-calendar-tooltip">{records.map((record) => <div key={record.id}><strong>{attendanceCheckTypeLabel(record.checkType)}</strong><span>{record.checkTime ? dayjs(record.checkTime).format('HH:mm') : '--'} · {attendanceStatusLabel(record.status)}</span>{record.abnormalReason ? <small>{attendanceAbnormalReasonLabel(record.abnormalReason)}</small> : null}</div>)}</div>
}

function attendanceCheckTypeLabel(value?: string): string {
  return ({ ON_DUTY: '上班打卡', OFF_DUTY: '下班打卡', IN: '上班打卡', OUT: '下班打卡' } as Record<string, string>)[value ?? ''] ?? '打卡'
}

function attendanceStatusLabel(value?: string): string {
  return ({ NORMAL: '正常', VALID: '正常', ABNORMAL: '异常', INVALID: '无效打卡' } as Record<string, string>)[value ?? ''] ?? '状态待确认'
}

function attendanceStatusColor(value?: string): string | undefined {
  return value === 'NORMAL' || value === 'VALID' ? 'success' : value === 'ABNORMAL' || value === 'INVALID' ? 'error' : undefined
}

function attendanceAbnormalReasonLabel(value?: string): string {
  if (!value) return '--'
  return ({ LATE: '迟到', EARLY_LEAVE: '早退', ABSENCE: '缺勤', MISSING_CHECKIN: '缺少打卡', OUT_OF_RANGE: '不在打卡范围内', INVALID_LOCATION: '打卡地点异常' } as Record<string, string>)[value] ?? '其他异常'
}

function PayslipWorkspace({ payslips, loading, error, year, onYearChange, onSelect }: { payslips: Payslip[] | null; loading: boolean; error: string | null; year: number; onYearChange: (year: number) => void; onSelect: (item: Payslip) => void }) {
  const years = [dayjs().year(), dayjs().year() - 1, dayjs().year() - 2].map((value) => ({ value, label: `${value} 年` }))
  return <Card className="workspace-card" title="工资条历史" extra={<Segmented value={year} options={years} onChange={(value) => onYearChange(Number(value))} />}>{loading ? <Skeleton active paragraph={{ rows: 8 }} /> : error ? <Alert type="error" showIcon message="工资条加载失败" description={error} /> : !payslips?.length ? <FloworaEmptyState variant="data" title="暂无可查看工资条" /> : <List className="profile-payslip-list" dataSource={payslips} renderItem={(item) => <List.Item actions={[<Button type="link" onClick={() => onSelect(item)}>查看明细</Button>]}><List.Item.Meta title={<Space><Typography.Text strong>{formatSalaryMonth(item.salaryMonth)}</Typography.Text><Tag color={payslipStatusColor(item.publishStatus)}>{payslipStatusLabel(item.publishStatus)}</Tag></Space>} description={item.firstReadTime ? `首次查看：${dayjs(item.firstReadTime).format('YYYY-MM-DD HH:mm')}` : '首次查看需要身份验证'} /></List.Item>} />}</Card>
}

function SecurityWorkspace({ canReadLogs, logs, preference, onPreferenceChange }: { canReadLogs: boolean; logs: LoginLog[] | null; preference: Preference; onPreferenceChange: (value: Preference) => void }) {
  const [saving, setSaving] = useState(false)
  const [changingPassword, setChangingPassword] = useState(false)
  const changePassword = useAuthStore((state) => state.changePassword)
  const navigate = useNavigate()
  const save = async () => { setSaving(true); try { onPreferenceChange(await profileApi.updatePreferences({ ...preference, theme: preference.theme ?? 'light' })); message.success('偏好设置已保存') } catch (cause) { showRequestError(cause) } finally { setSaving(false) } }
  const submitPassword = async (values: { currentPassword: string; newPassword: string; confirmPassword: string }) => { setChangingPassword(true); try { await changePassword(values); message.success('密码已修改，请使用新密码重新登录'); navigate('/login', { replace: true }) } catch (cause) { showRequestError(cause) } finally { setChangingPassword(false) } }
  return <section className="profile-workspace-grid"><Card className="workspace-card" title="账号安全"><div className="security-action-list"><div><LockOutlined /><span><strong>登录密码</strong><small>修改后会退出当前所有登录会话。</small></span><Button onClick={() => setChangingPassword(true)}>修改密码</Button></div><div><MobileOutlined /><span><strong>手机号绑定</strong><small>认证中心尚未提供本人解绑或换绑接口。</small></span><Tooltip title="等待后端提供本人手机号绑定管理接口"><Button disabled>解除绑定</Button></Tooltip></div></div></Card><Card className="workspace-card" title="偏好设置"><Form layout="vertical"><Form.Item label="界面主题"><Segmented value={preference.theme ?? 'light'} options={[{ value: 'light', label: '浅色' }, { value: 'dark', label: '深色' }]} onChange={(theme) => onPreferenceChange({ ...preference, theme: String(theme) })} /></Form.Item><Button type="primary" loading={saving} onClick={() => void save()}>保存偏好</Button></Form></Card>{canReadLogs && <Card className="workspace-card profile-workspace-wide" title="登录日志">{!logs ? <Skeleton active paragraph={{ rows: 4 }} /> : <Table<LoginLog> rowKey="id" pagination={{ pageSize: 10 }} scroll={{ x: 720 }} dataSource={logs} columns={[{ title: '时间', dataIndex: 'loginTime', render: formatDateTime }, { title: '结果', dataIndex: 'loginResult', render: (value) => <Tag color={loginResultColor(value)}>{loginResultLabel(value)}</Tag> }, { title: 'IP', dataIndex: 'loginIp' }, { title: '设备', dataIndex: 'userAgent', ellipsis: true }, { title: '失败原因', dataIndex: 'failReason', ellipsis: true }]} />}</Card>}<ChangePasswordModal open={changingPassword} onClose={() => setChangingPassword(false)} onSubmit={submitPassword} /></section>
}

function ChangePasswordModal({ open, onClose, onSubmit }: { open: boolean; onClose: () => void; onSubmit: (values: { currentPassword: string; newPassword: string; confirmPassword: string }) => Promise<void> }) { const [form] = Form.useForm<{ currentPassword: string; newPassword: string; confirmPassword: string }>(); const [saving, setSaving] = useState(false); const submit = async () => { const values = await form.validateFields(); setSaving(true); try { await onSubmit(values) } finally { setSaving(false) } }; return <Modal title="修改登录密码" open={open} onCancel={onClose} onOk={() => void submit()} confirmLoading={saving} okText="修改并重新登录" destroyOnHidden><Alert type="warning" showIcon message="修改后当前会话将失效" description="请使用新密码重新登录。" /><Form form={form} layout="vertical" className="profile-edit-form"><Form.Item label="当前密码" name="currentPassword" rules={[{ required: true, message: '请输入当前密码' }]}><Input.Password autoComplete="current-password" /></Form.Item><Form.Item label="新密码" name="newPassword" rules={[{ required: true, min: 8, max: 128, message: '新密码长度为 8 至 128 位' }, { pattern: /(?=.*[a-z])(?=.*[A-Z])(?=.*\d)/, message: '新密码需同时包含大小写字母和数字' }]}><Input.Password autoComplete="new-password" /></Form.Item><Form.Item label="确认新密码" name="confirmPassword" dependencies={['newPassword']} rules={[{ required: true, message: '请再次输入新密码' }, ({ getFieldValue }) => ({ validator(_, value) { return !value || getFieldValue('newPassword') === value ? Promise.resolve() : Promise.reject(new Error('两次输入的新密码不一致')) } })]}><Input.Password autoComplete="new-password" /></Form.Item></Form></Modal> }

function EditableProfileDrawer({ open, profile, prefill, onClose, onSaved, onConflict }: { open: boolean; profile: ProfileData; prefill: EditableProfile | null; onClose: () => void; onSaved: () => void; onConflict: () => void }) {
  const [form] = Form.useForm<EditableProfile>(); const [saving, setSaving] = useState(false); const [conflict, setConflict] = useState(false)
  useEffect(() => { if (open) { setConflict(false); form.setFieldsValue({ ...pickEditable(profile.personalInfo), ...prefill }) } }, [form, open, prefill, profile.personalInfo])
  const save = async () => { const values = await form.validateFields(); setSaving(true); try { await profileApi.updateEditableInfo(values, profile.version); message.success('资料已更新'); onSaved() } catch (cause) { if (cause instanceof ApiError && cause.status === 409) setConflict(true); else showRequestError(cause) } finally { setSaving(false) } }
  return <Drawer title="编辑个人资料" open={open} onClose={onClose} width="min(520px, 100vw)" destroyOnHidden extra={<Button type="primary" loading={saving} onClick={() => void save()}>保存</Button>}><Space direction="vertical" size={16} className="full-width"><Alert showIcon type="info" message="仅可编辑个人联系信息" description="姓名、工号、部门、岗位、薪资和身份信息由后端控制。" />{conflict && <Alert type="warning" showIcon message="资料已被更新" description="刷新后载入最新资料，请确认后重新编辑。" action={<Button size="small" onClick={onConflict}>刷新资料</Button>} />}</Space><Form form={form} layout="vertical" className="profile-edit-form"><Form.Item label="邮箱" name="email" rules={[{ type: 'email', message: '请输入有效的邮箱地址' }]}><Input /></Form.Item><Form.Item label="现居住地址" name="currentAddress"><Input.TextArea rows={3} maxLength={200} /></Form.Item><Form.Item label="生日" name="birthday"><Input placeholder="YYYY-MM-DD" /></Form.Item><Form.Item label="紧急联系人" name="emergencyContact"><Input maxLength={64} /></Form.Item><Form.Item label="紧急联系电话" name="emergencyPhone"><Input maxLength={32} /></Form.Item></Form></Drawer>
}

function SecondFactorModal({ open, payslip, loading, onCancel, onVerify }: { open: boolean; payslip: Payslip | null; loading: boolean; onCancel: () => void; onVerify: (password: string) => Promise<void> }) { const [form] = Form.useForm<{ password: string }>(); return <Modal title="验证身份以查看工资条" open={open} onCancel={onCancel} confirmLoading={loading} okText="验证并查看" onOk={() => form.validateFields().then((values) => onVerify(values.password))} destroyOnHidden><Typography.Paragraph type="secondary">{formatSalaryMonth(payslip?.salaryMonth)} 工资条需要当前密码完成一次性二次验证。</Typography.Paragraph><Form form={form} layout="vertical"><Form.Item label="当前密码" name="password" rules={[{ required: true, message: '请输入当前密码' }]}><Input.Password prefix={<LockOutlined />} autoComplete="current-password" /></Form.Item></Form></Modal> }

function PayslipDetailModal({ detail, onClose }: { detail: PayslipDetail | null; onClose: () => void }) { return <Modal title={`${formatSalaryMonth(detail?.salaryMonth)} 工资条`} open={Boolean(detail)} onCancel={onClose} footer={<Button onClick={onClose}>关闭</Button>} width="min(760px, 96vw)">{detail && <Space direction="vertical" size={20} className="payslip-detail"><Descriptions column={2} items={[{ key: 'gross', label: '应发工资', children: formatCurrency(detail.grossSalary) }, { key: 'deduction', label: '扣款', children: formatCurrency(detail.deductionAmount) }, { key: 'tax', label: '个税', children: formatCurrency(detail.taxAmount) }, { key: 'net', label: '实发工资', children: formatCurrency(detail.netSalary) }]} /><Table rowKey={(record, index) => `${record.itemCode ?? 'item'}-${index}`} size="small" pagination={false} dataSource={detail.items ?? []} columns={[{ title: '项目', dataIndex: 'itemName' }, { title: '类型', dataIndex: 'itemType' }, { title: '金额', dataIndex: 'amount', render: formatCurrency }]} /></Space>}</Modal> }

const accountStatusLabels: Record<string, string> = { ACTIVE: '正常使用', LOCKED: '账号已锁定', DISABLED: '账号已停用', PASSWORD_EXPIRED: '需修改密码' }
const leaveTypeLabels: Record<string, string> = { ANNUAL: '年假', SICK: '病假', PERSONAL: '事假', MARRIAGE: '婚假', MATERNITY: '产假', BEREAVEMENT: '丧假', COMP_TIME: '调休' }
const monthlySummaryStatusLabels: Record<string, string> = { DRAFT: '待确认', PENDING: '待确认', CONFIRMED: '已确认', FINALIZED: '已确认', APPROVED: '已确认' }
const processTypeLabels: Record<string, string> = { CHECKIN_FIX_APPROVAL: '补卡审批', OVERTIME_APPROVAL: '加班审批', LEAVE_APPROVAL: '请假审批', ONBOARD_APPROVAL: '入职审批', REGULAR_APPROVAL: '转正审批', TRANSFER_APPROVAL: '调岗审批', RESIGN_APPROVAL: '离职审批', SALARY_BATCH_APPROVAL: '薪资批次审批', ATTENDANCE_CORRECTION: '补卡审批', SHORT_LEAVE: '短期请假审批', LONG_LEAVE: '多级请假审批', ONBOARDING: '入职审批', REGULARIZATION: '转正审批', TRANSFER: '调岗审批', RESIGNATION: '离职审批', PAYROLL_BATCH: '薪资批次审批' }
const processStatusLabels: Record<string, string> = { RUNNING: '审批中', PENDING: '待处理', APPROVED: '已通过', REJECTED: '已驳回', CANCELLED: '已撤回', TERMINATED: '已终止', ESCALATED: '已升级' }
const payslipStatusLabels: Record<string, string> = { PUBLISHED: '待查看', READ: '已查看' }
const loginResultLabels: Record<string, string> = { SUCCESS: '登录成功', FAIL: '登录失败' }

function accountStatusLabel(value?: string): string { return value ? accountStatusLabels[value] ?? '状态待确认' : '账号状态待同步' }
function accountStatusColor(value?: string): string | undefined { return value === 'ACTIVE' ? 'success' : value === 'PASSWORD_EXPIRED' ? 'warning' : value ? 'error' : undefined }
function leaveTypeLabel(value?: string): string { return value ? leaveTypeLabels[value] ?? '假期类型待确认' : '假期类型待确认' }
function monthlySummaryStatusLabel(value?: string): string { return value ? monthlySummaryStatusLabels[value] ?? '状态待确认' : '状态待确认' }
function monthlySummaryStatusColor(value?: string): string | undefined { return value === 'CONFIRMED' || value === 'FINALIZED' || value === 'APPROVED' ? 'success' : value === 'DRAFT' || value === 'PENDING' ? 'processing' : undefined }
function processTypeLabel(value?: string): string { return value ? processTypeLabels[value] ?? '审批类型待确认' : '审批类型待确认' }
function processStatusLabel(value?: string): string { return value ? processStatusLabels[value] ?? '状态待确认' : '状态待确认' }
function processStatusColor(value?: string): string | undefined { return value === 'APPROVED' ? 'success' : value === 'RUNNING' || value === 'PENDING' ? 'processing' : value === 'REJECTED' || value === 'TERMINATED' ? 'error' : value === 'CANCELLED' ? 'default' : 'warning' }
function payslipStatusLabel(value?: string): string { return value ? payslipStatusLabels[value] ?? '状态待确认' : '状态待确认' }
function payslipStatusColor(value?: string): string | undefined { return value === 'READ' ? 'success' : value === 'PUBLISHED' ? 'processing' : undefined }
function loginResultLabel(value?: string): string { return value ? loginResultLabels[value] ?? '结果待确认' : '结果待确认' }
function loginResultColor(value?: string): string | undefined { return value === 'SUCCESS' ? 'success' : value === 'FAIL' ? 'error' : undefined }
function formatDate(value?: string | null): string { return value && dayjs(value).isValid() ? dayjs(value).format('YYYY-MM-DD') : '--' }
function formatDateTime(value?: string): string { return value && dayjs(value).isValid() ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--' }
function formatSalaryMonth(value?: string): string { return value && dayjs(value).isValid() ? dayjs(value).format('YYYY年MM月') : '--' }
function formatCurrency(value?: number): string { return typeof value === 'number' && Number.isFinite(value) ? new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY', minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value) : '--' }

function pickEditable(value?: EditableProfile): EditableProfile { return editableFields.reduce<EditableProfile>((result, key) => ({ ...result, [key]: value?.[key] ?? undefined }), {}) }
function canAccessMenu(path: string, menus: ReturnType<typeof useAuthStore.getState>['menus']): boolean { return menus.flatMap(function flatten(menu): string[] { return [...(menu.path ? [menu.path] : []), ...menu.children.flatMap(flatten)] }).some((allowed) => path === allowed || path.startsWith(`${allowed}/`)) }
function readRequestError(error: unknown): string { return error instanceof Error ? error.message : '请求失败，请稍后重试' }
function showRequestError(error: unknown): void { message.error(readRequestError(error)) }
