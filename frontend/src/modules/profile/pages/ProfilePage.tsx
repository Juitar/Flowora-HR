import { EditOutlined, LockOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Descriptions, Drawer, Form, Input, Modal, Segmented, Skeleton, Space, Table, Tag, Typography, message } from 'antd'
import type { TableColumnsType } from 'antd'
import dayjs from 'dayjs'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { isConflictError } from '../../../shared/http/client'
import { useAuthStore } from '../../auth/store'
import { profileApi } from '../api'
import type { AttendanceData, EditableProfile, LoginLog, Payslip, PayslipDetail, Preference, ProfileData } from '../types'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'

type ProfileTab = 'overview' | 'info' | 'attendance' | 'payslips' | 'security'

const editableFields: Array<keyof EditableProfile> = ['email', 'currentAddress', 'birthday', 'emergencyContact', 'emergencyPhone']

export default function ProfilePage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const permissions = useAuthStore((state) => state.permissions)
  const [profile, setProfile] = useState<ProfileData | null>(null)
  const [dashboard, setDashboard] = useState<Record<string, unknown> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [editing, setEditing] = useState(false)
  const [attendance, setAttendance] = useState<AttendanceData | null>(null)
  const [payslips, setPayslips] = useState<Payslip[] | null>(null)
  const [logs, setLogs] = useState<LoginLog[] | null>(null)
  const [payslipDetail, setPayslipDetail] = useState<PayslipDetail | null>(null)
  const [selectedPayslip, setSelectedPayslip] = useState<Payslip | null>(null)
  const [verifying, setVerifying] = useState(false)
  const [preference, setPreference] = useState<Preference>({})

  const tabs = useMemo(() => ([
    { value: 'overview', label: '概览', enabled: permissions.includes('profile:me:view') },
    { value: 'info', label: '资料', enabled: permissions.includes('profile:me:view') },
    { value: 'attendance', label: '考勤', enabled: permissions.includes('profile:attendance:view') },
    { value: 'payslips', label: '工资条', enabled: permissions.includes('profile:payslip:view') },
    { value: 'security', label: '安全', enabled: permissions.includes('profile:security:manage') || permissions.includes('profile:me:update') },
  ] as const).filter((tab) => tab.enabled), [permissions])
  const currentTab = (tabs.some((tab) => tab.value === searchParams.get('tab')) ? searchParams.get('tab') : tabs[0]?.value ?? 'overview') as ProfileTab

  const reloadBase = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const [nextDashboard, nextProfile] = await Promise.all([profileApi.dashboard(), profileApi.me()])
      setDashboard(nextDashboard)
      setProfile(nextProfile)
    } catch (error) {
      setError(error instanceof Error ? error.message : '个人中心加载失败')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { void reloadBase() }, [reloadBase])
  useEffect(() => {
    const month = dayjs().format('YYYY-MM')
    if (currentTab === 'attendance' && !attendance) void profileApi.attendance(month).then(setAttendance).catch(showRequestError)
    if (currentTab === 'payslips' && !payslips) void profileApi.payslips(dayjs().year()).then(setPayslips).catch(showRequestError)
    if (currentTab === 'security' && permissions.includes('profile:security:manage') && !logs) void profileApi.loginLogs().then(setLogs).catch(showRequestError)
  }, [attendance, currentTab, logs, payslips, permissions])

  const changeTab = (tab: ProfileTab) => {
    const next = new URLSearchParams(searchParams)
    next.set('tab', tab)
    setSearchParams(next, { replace: true })
  }

  if (loading) return <main className="profile-page"><Skeleton active paragraph={{ rows: 12 }} /></main>
  if (error) return <main className="profile-page"><Alert type="error" showIcon message="个人中心加载失败" description={error} action={<Button size="small" icon={<ReloadOutlined />} onClick={() => void reloadBase()}>重试</Button>} /></main>
  if (!profile) return <main className="profile-page"><FloworaEmptyState title="未关联员工档案" description="请联系 HR 完成员工档案关联。" /></main>

  return <main className="profile-page" aria-label="个人中心">
    <section className="profile-hero glass-card">
      <div><span className="profile-kicker">MY WORKSPACE</span><Typography.Title level={1}>{profile.personalInfo?.name ?? profile.employeeNo ?? '我的档案'}</Typography.Title><Typography.Text type="secondary">{profile.employeeNo ?? '--'} · {profile.workInfo?.jobLevel ?? '岗位信息待同步'}</Typography.Text></div>
      {permissions.includes('profile:me:update') && <Button icon={<EditOutlined />} onClick={() => setEditing(true)}>编辑资料</Button>}
    </section>
    <Segmented className="profile-tabs" value={currentTab} options={tabs.map(({ value, label }) => ({ value, label }))} onChange={(value) => changeTab(value as ProfileTab)} />
    {currentTab === 'overview' && <Overview dashboard={dashboard} profile={profile} onOpenPayslips={() => changeTab('payslips')} />}
    {currentTab === 'info' && <ProfileInfo profile={profile} />}
    {currentTab === 'attendance' && <AttendancePanel data={attendance} />}
    {currentTab === 'payslips' && <PayslipPanel payslips={payslips} onSelect={setSelectedPayslip} />}
    {currentTab === 'security' && <SecurityPanel canReadLogs={permissions.includes('profile:security:manage')} logs={logs} preference={preference} onPreferenceChange={setPreference} />}
    <EditableProfileDrawer open={editing} profile={profile} onClose={() => setEditing(false)} onSaved={() => { setEditing(false); void reloadBase() }} onConflict={() => { setEditing(false); void reloadBase() }} />
    <SecondFactorModal
      payslip={selectedPayslip}
      open={Boolean(selectedPayslip && !payslipDetail)}
      loading={verifying}
      onCancel={() => setSelectedPayslip(null)}
      onVerify={async (password) => {
        if (!selectedPayslip) return
        setVerifying(true)
        try {
          const ticket = await profileApi.secondFactor(selectedPayslip.id, password)
          const detail = await profileApi.payslip(selectedPayslip.id, ticket)
          setPayslipDetail(detail)
        } catch (error) { showRequestError(error) } finally { setVerifying(false) }
      }}
    />
    <PayslipDetailModal detail={payslipDetail} onClose={() => { setPayslipDetail(null); setSelectedPayslip(null) }} />
  </main>
}

function Overview({ dashboard, profile, onOpenPayslips }: { dashboard: Record<string, unknown> | null; profile: ProfileData; onOpenPayslips: () => void }) {
  const degraded = Array.isArray(dashboard?.degradedCards) ? dashboard.degradedCards.join('、') : ''
  return <section className="profile-content-grid">
    {degraded && <Alert showIcon type="info" message="部分个人摘要暂不可用" description={`暂不可用区域：${degraded}`} />}
    <Card className="workspace-card" title="档案摘要"><Descriptions column={1} size="small" items={[{ key: 'hire', label: '入职日期', children: profile.hireDate ?? '--' }, { key: 'account', label: '账号状态', children: profile.accountStatus ?? '--' }, { key: 'location', label: '工作地点', children: profile.workInfo?.workLocation ?? '--' }]} /></Card>
    <Card className="workspace-card" title="工资条" extra={<Button type="link" onClick={onOpenPayslips}>查看全部</Button>}><Typography.Text type="secondary">工资条金额与明细仅在二次验证后显示。</Typography.Text></Card>
  </section>
}

function ProfileInfo({ profile }: { profile: ProfileData }) {
  const info = profile.personalInfo
  return <Card className="workspace-card" title="个人资料"><Descriptions column={2} items={[
    { key: 'name', label: '姓名', children: info?.name ?? '--' }, { key: 'number', label: '工号', children: profile.employeeNo ?? '--' },
    { key: 'email', label: '邮箱', children: info?.email ?? '--' }, { key: 'phone', label: '联系电话', children: info?.phone ?? '--' },
    { key: 'address', label: '现居住地址', children: info?.currentAddress ?? '--' }, { key: 'contact', label: '紧急联系人', children: info?.emergencyContact ?? '--' },
    { key: 'contactPhone', label: '紧急联系电话', children: info?.emergencyPhone ?? '--' }, { key: 'birthday', label: '生日', children: info?.birthday ?? '--' },
  ]} /></Card>
}

function AttendancePanel({ data }: { data: AttendanceData | null }) {
  if (!data) return <Skeleton active paragraph={{ rows: 7 }} />
  const columns: TableColumnsType<AttendanceData['records'][number]> = [
    { title: '日期', dataIndex: 'workDate' }, { title: '类型', dataIndex: 'checkType' }, { title: '打卡时间', dataIndex: 'checkTime', render: (value) => value ? dayjs(value).format('MM-DD HH:mm') : '--' }, { title: '状态', dataIndex: 'status', render: (value) => <Tag>{value}</Tag> }, { title: '异常原因', dataIndex: 'abnormalReason', ellipsis: true },
  ]
  return <section className="profile-content-grid"><Card className="workspace-card" title={`${data.month} 考勤记录`}><Table rowKey="id" columns={columns} dataSource={data.records} pagination={false} scroll={{ x: 760 }} /></Card><Card className="workspace-card" title="假期余额">{data.leaveBalances.length ? <Descriptions column={1} items={data.leaveBalances.map((balance) => ({ key: balance.leaveType, label: balance.leaveType, children: `${balance.remainingHours ?? '--'} 小时` }))} /> : <FloworaEmptyState title="暂无假期余额" />}</Card></section>
}

function PayslipPanel({ payslips, onSelect }: { payslips: Payslip[] | null; onSelect: (payslip: Payslip) => void }) {
  if (!payslips) return <Skeleton active paragraph={{ rows: 7 }} />
  return <Card className="workspace-card" title="我的工资条"><Table rowKey="id" dataSource={payslips} pagination={false} columns={[
    { title: '薪资月份', dataIndex: 'salaryMonth' }, { title: '发布状态', dataIndex: 'publishStatus', render: (value) => <Tag>{value}</Tag> }, { title: '首次查看', dataIndex: 'firstReadTime', render: (value) => value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '未查看' }, { title: '操作', render: (_, record) => <Button type="link" onClick={() => onSelect(record)}>查看</Button> },
  ]} /></Card>
}

function SecurityPanel({ canReadLogs, logs, preference, onPreferenceChange }: { canReadLogs: boolean; logs: LoginLog[] | null; preference: Preference; onPreferenceChange: (value: Preference) => void }) {
  const [saving, setSaving] = useState(false)
  const savePreference = async () => {
    setSaving(true)
    try {
      const next = await profileApi.updatePreferences({ ...preference, theme: preference.theme ?? 'light' })
      onPreferenceChange(next)
      message.success('偏好设置已保存')
    } catch (error) { showRequestError(error) } finally { setSaving(false) }
  }
  return <section className="profile-content-grid">{canReadLogs && <Card className="workspace-card" title="登录日志">{!logs ? <Skeleton active paragraph={{ rows: 4 }} /> : <Table<LoginLog> rowKey="id" pagination={false} scroll={{ x: 720 }} dataSource={logs} columns={[{ title: '时间', dataIndex: 'loginTime', render: (value) => value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--' }, { title: '结果', dataIndex: 'loginResult', render: (value) => <Tag>{value}</Tag> }, { title: 'IP', dataIndex: 'loginIp' }, { title: '设备', dataIndex: 'userAgent', ellipsis: true }, { title: '失败原因', dataIndex: 'failReason', ellipsis: true }]} />}</Card>}<Card className="workspace-card" title="偏好设置"><Form layout="vertical"><Form.Item label="界面主题"><Segmented value={preference.theme ?? 'light'} options={[{ value: 'light', label: '浅色' }, { value: 'dark', label: '深色' }]} onChange={(theme) => onPreferenceChange({ ...preference, theme: String(theme) })} /></Form.Item><Button type="primary" loading={saving} onClick={() => void savePreference()}>保存偏好</Button></Form></Card></section>
}

function EditableProfileDrawer({ open, profile, onClose, onSaved, onConflict }: { open: boolean; profile: ProfileData; onClose: () => void; onSaved: () => void; onConflict: () => void }) {
  const [form] = Form.useForm<EditableProfile>()
  const [saving, setSaving] = useState(false)
  const [conflict, setConflict] = useState(false)
  useEffect(() => { if (open) { setConflict(false); form.setFieldsValue(pickEditable(profile.personalInfo)) } }, [form, open, profile.personalInfo])
  const save = async () => {
    const values = await form.validateFields()
    setSaving(true)
    try { await profileApi.updateEditableInfo(values, profile.version); message.success('资料已更新'); onSaved() } catch (error) {
      if (isConflictError(error)) setConflict(true)
      else showRequestError(error)
    } finally { setSaving(false) }
  }
  return <Drawer title="编辑个人资料" open={open} onClose={onClose} width="min(520px, 100vw)" destroyOnHidden extra={<Button type="primary" loading={saving} onClick={() => void save()}>保存</Button>}><Space direction="vertical" size={16} className="full-width"><Alert showIcon type="info" message="仅可编辑个人联系信息" description="姓名、工号、部门、岗位、薪资和身份信息由后端控制。" />{conflict && <Alert type="warning" showIcon message="资料已被更新" description="当前输入仍保留。刷新后会载入最新资料，请确认后重新编辑。" action={<Button size="small" onClick={onConflict}>刷新资料</Button>} />}</Space><Form form={form} layout="vertical" className="profile-edit-form"><Form.Item label="邮箱" name="email" rules={[{ type: 'email', message: '请输入有效的邮箱地址' }]}><Input /></Form.Item><Form.Item label="现居住地址" name="currentAddress"><Input.TextArea rows={3} maxLength={200} /></Form.Item><Form.Item label="生日" name="birthday"><Input placeholder="YYYY-MM-DD" /></Form.Item><Form.Item label="紧急联系人" name="emergencyContact"><Input maxLength={64} /></Form.Item><Form.Item label="紧急联系电话" name="emergencyPhone"><Input maxLength={32} /></Form.Item></Form></Drawer>
}

function SecondFactorModal({ open, payslip, loading, onCancel, onVerify }: { open: boolean; payslip: Payslip | null; loading: boolean; onCancel: () => void; onVerify: (password: string) => Promise<void> }) {
  const [form] = Form.useForm<{ password: string }>()
  return <Modal title="验证身份以查看工资条" open={open} onCancel={onCancel} confirmLoading={loading} okText="验证并查看" onOk={() => form.validateFields().then((values) => onVerify(values.password))} destroyOnHidden><Typography.Paragraph type="secondary">{payslip?.salaryMonth} 工资条需要当前密码完成一次性二次验证。</Typography.Paragraph><Form form={form} layout="vertical"><Form.Item label="当前密码" name="password" rules={[{ required: true, message: '请输入当前密码' }]}><Input.Password prefix={<LockOutlined />} autoComplete="current-password" /></Form.Item></Form></Modal>
}

function PayslipDetailModal({ detail, onClose }: { detail: PayslipDetail | null; onClose: () => void }) {
  return <Modal title={`${detail?.salaryMonth ?? ''} 工资条`} open={Boolean(detail)} onCancel={onClose} footer={<Button onClick={onClose}>关闭</Button>} width="min(760px, 96vw)">{detail && <Space direction="vertical" size={20} className="payslip-detail"><Descriptions column={2} items={[{ key: 'gross', label: '应发工资', children: detail.grossSalary ?? '--' }, { key: 'deduction', label: '扣款', children: detail.deductionAmount ?? '--' }, { key: 'tax', label: '个税', children: detail.taxAmount ?? '--' }, { key: 'net', label: '实发工资', children: detail.netSalary ?? '--' }]} /><Table rowKey={(record, index) => `${record.itemCode ?? 'item'}-${index}`} size="small" pagination={false} dataSource={detail.items ?? []} columns={[{ title: '项目', dataIndex: 'itemName' }, { title: '类型', dataIndex: 'itemType' }, { title: '金额', dataIndex: 'amount' }]} /></Space>}</Modal>
}

function pickEditable(value?: EditableProfile): EditableProfile { return editableFields.reduce<EditableProfile>((result, key) => ({ ...result, [key]: value?.[key] ?? undefined }), {}) }
function showRequestError(error: unknown): void { message.error(error instanceof Error ? error.message : '请求失败，请稍后重试') }
