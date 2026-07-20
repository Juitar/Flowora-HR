import { KeyOutlined, LockOutlined, ReloadOutlined, SafetyCertificateOutlined, UnlockOutlined } from '@ant-design/icons'
import { Alert, Breadcrumb, Button, Card, Descriptions, Drawer, Form, Input, Modal, Select, Space, Table, Tag, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useCallback, useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { FloworaState, type RemoteStatus } from '../../../shared/components/FloworaState'
import { permissionApi, type Account, type AccountStatus } from '../permissionApi'

const statusOptions = [{ value: 'ACTIVE', label: '启用' }, { value: 'DISABLED', label: '禁用' }, { value: 'LOCKED', label: '已锁定' }, { value: 'PASSWORD_EXPIRED', label: '待改密' }]
const label = (value: string) => statusOptions.find((item) => item.value === value)?.label ?? value

export default function UserManagementPage() {
  const [params, setParams] = useSearchParams()
  const page = Math.max(1, Number(params.get('page')) || 1)
  const status = params.get('status') || undefined
  const keyword = params.get('keyword') || ''
  const [draftKeyword, setDraftKeyword] = useState(keyword)
  const [draftStatus, setDraftStatus] = useState(status)
  const [data, setData] = useState<{ total: number; records: Account[] }>({ total: 0, records: [] })
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [selected, setSelected] = useState<Account | null>(null)
  const [resetting, setResetting] = useState<Account | null>(null)
  const [pendingId, setPendingId] = useState<string | null>(null)
  const updateQuery = (updates: Record<string, string | undefined>) => { const next = new URLSearchParams(params); Object.entries(updates).forEach(([key, value]) => value ? next.set(key, value) : next.delete(key)); setParams(next, { replace: true }) }
  const load = useCallback(async () => { setLoading(true); setError(''); try { const result = await permissionApi.accounts({ page, pageSize: 20, status, keyword: keyword || undefined }); setData(result) } catch (cause) { setError(cause instanceof Error ? cause.message : '用户列表加载失败') } finally { setLoading(false) } }, [keyword, page, status])
  useEffect(() => { setDraftKeyword(keyword); setDraftStatus(status) }, [keyword, status]); useEffect(() => { void load() }, [load])
  const runCommand = async (account: Account, action: 'enable' | 'disable' | 'unlock') => { setPendingId(account.userId); try { await permissionApi.setAccountStatus(account.userId, action); message.success(`账号已${action === 'disable' ? '禁用' : action === 'unlock' ? '解锁' : '启用'}`); await load() } catch (cause) { message.error(cause instanceof Error ? cause.message : '账号操作失败') } finally { setPendingId(null) } }
  const columns: ColumnsType<Account> = [{ title: '用户', dataIndex: 'realName', render: (_, item) => <Space direction="vertical" size={0}><Typography.Text strong>{item.realName ?? item.employeeNo ?? '--'}</Typography.Text><Typography.Text type="secondary">{item.employeeNo ?? '--'}</Typography.Text></Space> }, { title: '联系方式', dataIndex: 'mobile', render: (_, item) => item.mobile ?? item.email ?? '--' }, { title: '状态', dataIndex: 'status', render: (value) => <Tag color={value === 'ACTIVE' ? 'success' : value === 'LOCKED' ? 'error' : 'default'}>{label(value)}</Tag> }, { title: '最近登录', dataIndex: 'lastLoginTime', render: (value) => value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--' }, { title: '操作', fixed: 'right', render: (_, item) => <Space size={4}><Button type="link" size="small" onClick={() => setSelected(item)}>详情</Button>{item.status === 'DISABLED' ? <Button type="link" size="small" loading={pendingId === item.userId} onClick={() => void runCommand(item, 'enable')}>启用</Button> : <Button danger type="link" size="small" loading={pendingId === item.userId} onClick={() => Modal.confirm({ title: '确认禁用账号？', content: `禁用 ${item.realName ?? item.employeeNo} 后该账号会被强制退出。`, onOk: () => runCommand(item, 'disable') })}>禁用</Button>}{item.status === 'LOCKED' && <Button type="link" size="small" icon={<UnlockOutlined />} loading={pendingId === item.userId} onClick={() => void runCommand(item, 'unlock')}>解锁</Button>}<Button type="link" size="small" icon={<KeyOutlined />} onClick={() => setResetting(item)}>重置密码</Button></Space> }]
  const pageStatus: RemoteStatus = error
    ? 'error'
    : loading && data.records.length === 0
      ? 'loading'
      : data.records.length === 0
        ? 'empty'
        : 'success'

  return <main className="system-page"><SystemHeader title="用户管理" description="查询账号并执行已确认的账号安全命令。" /><Card className="workspace-card"><div className="system-filter-bar"><Input value={draftKeyword} onChange={(event) => setDraftKeyword(event.target.value)} placeholder="搜索姓名、工号或邮箱" allowClear /><Select value={draftStatus} onChange={setDraftStatus} placeholder="账号状态" allowClear options={statusOptions} /><Button type="primary" onClick={() => updateQuery({ page: '1', keyword: draftKeyword || undefined, status: draftStatus })}>查询</Button><Button onClick={() => { setDraftKeyword(''); setDraftStatus(undefined); updateQuery({ page: '1', keyword: undefined, status: undefined }) }}>重置</Button><Button icon={<ReloadOutlined />} onClick={() => void load()}>刷新</Button></div><FloworaState status={pageStatus} message={error} onRetry={() => void load()} emptyTitle="暂无用户记录" emptyVariant="records"><Table rowKey="userId" columns={columns} dataSource={data.records} loading={loading} scroll={{ x: 900 }} pagination={{ current: page, pageSize: 20, total: data.total, showSizeChanger: false, onChange: (next) => updateQuery({ page: String(next) }) }} /></FloworaState></Card><AccountDrawer account={selected} onClose={() => setSelected(null)} /><ResetPasswordModal account={resetting} onClose={() => setResetting(null)} onSaved={() => { setResetting(null); void load() }} /></main>
}

export function SystemHeader({ title, description, trail = [] }: { title: string; description: string; trail?: string[] }) { const navigate = useNavigate(); return <><Breadcrumb items={[{ title: '系统管理', onClick: () => navigate('/system') }, ...trail.map((item) => ({ title: item })), { title }]} /><section className="system-subpage-header glass-card"><div><Typography.Text className="profile-kicker">SYSTEM MANAGEMENT</Typography.Text><Typography.Title level={2}>{title}</Typography.Title><Typography.Text type="secondary">{description}</Typography.Text></div></section></> }
function AccountDrawer({ account, onClose }: { account: Account | null; onClose: () => void }) { return <Drawer title="账号详情" open={Boolean(account)} onClose={onClose} width="min(520px, 100vw)">{account && <Descriptions column={1} items={[{ key: 'name', label: '姓名', children: account.realName ?? '--' }, { key: 'no', label: '工号', children: account.employeeNo ?? '--' }, { key: 'email', label: '邮箱', children: account.email ?? '--' }, { key: 'mobile', label: '手机号', children: account.mobile ?? '--' }, { key: 'status', label: '状态', children: label(account.status) }, { key: 'last', label: '最近登录', children: account.lastLoginTime ? dayjs(account.lastLoginTime).format('YYYY-MM-DD HH:mm:ss') : '--' }, { key: 'ip', label: '最近 IP', children: account.lastLoginIp ?? '--' }, { key: 'failed', label: '连续失败次数', children: account.failedLoginCount }]} />}</Drawer> }
function ResetPasswordModal({ account, onClose, onSaved }: { account: Account | null; onClose: () => void; onSaved: () => void }) { const [form] = Form.useForm<{ password: string }>(); const [saving, setSaving] = useState(false); const submit = async () => { if (!account) return; const { password } = await form.validateFields(); setSaving(true); try { await permissionApi.resetPassword(account.userId, password); message.success('密码已重置，账号下次登录需修改密码'); onSaved() } catch (cause) { message.error(cause instanceof Error ? cause.message : '密码重置失败') } finally { setSaving(false) } }; return <Modal title="重置用户密码" open={Boolean(account)} onCancel={onClose} onOk={() => void submit()} confirmLoading={saving} destroyOnHidden><Alert type="warning" showIcon icon={<SafetyCertificateOutlined />} message="重置后将使该账号现有会话失效。" /><Form form={form} layout="vertical" className="profile-edit-form"><Form.Item label="新密码" name="password" rules={[{ required: true, message: '请输入新密码' }, { pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,128}$/, message: '密码需为 8-128 位，并包含大写、小写字母和数字' }]}><Input.Password prefix={<LockOutlined />} autoComplete="new-password" /></Form.Item></Form></Modal> }
