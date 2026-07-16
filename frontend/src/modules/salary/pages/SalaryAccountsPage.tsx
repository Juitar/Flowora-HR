import { useMemo, useState } from 'react'
import { Button, DatePicker, Drawer, Form, Input, message, Popconfirm, Select, Space, Table, Tag, Tooltip } from 'antd'
import { EditOutlined, PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import dayjs, { type Dayjs } from 'dayjs'
import { Link } from 'react-router-dom'
import { SalaryShell } from '../components/SalaryShell'
import { SalaryState } from '../components/SalaryState'
import { salaryApi, SalaryApiError } from '../api/salaryApi'
import { useSalaryQuery } from '../hooks/useSalaryQuery'
import type { SalaryAccount } from '../types/salary'
import { useAuthStore } from '../../auth/store'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'

interface AccountFormValues { accountName: string; description?: string; scopeType: string; effectiveDate: Dayjs; status: string }

function scopeValues(value: string): Array<string | number> {
  const trimmed = value.trim()
  if (!trimmed.startsWith('[') || !trimmed.endsWith(']')) return []
  const body = trimmed.slice(1, -1).trim()
  if (!body) return []
  return body.split(',').map((item) => item.trim().replace(/^"|"$/g, '')).filter((item) => /^\d+$/.test(item))
}

export default function SalaryAccountsPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canManageItems = hasAnySalaryPermission(permissions, salaryPermissions.itemManage)
  const [page, setPage] = useState(1)
  const [keyword, setKeyword] = useState('')
  const [submittedKeyword, setSubmittedKeyword] = useState('')
  const [status, setStatus] = useState<string>()
  const [editing, setEditing] = useState<SalaryAccount>()
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<AccountFormValues>()
  const query = useSalaryQuery((signal) => salaryApi.accounts({ page, size: 20, status, keyword: submittedKeyword || undefined }, signal), [page, status, submittedKeyword])
  const edit = (row: SalaryAccount) => { setEditing(row); form.setFieldsValue({ accountName: row.accountName, description: row.description ?? '', scopeType: row.scopeType, effectiveDate: dayjs(row.effectiveDate), status: row.status }) }
  const save = async () => {
    if (!editing) return
    const values = await form.validateFields()
    const preserved = scopeValues(editing.scopeValues)
    if (!preserved.length) { message.error('原账套适用范围无法解析，请勿保存'); return }
    setSaving(true)
    try {
      await salaryApi.updateAccount(editing.id, { ...values, description: values.description || null, scopeValues: preserved, effectiveDate: values.effectiveDate.format('YYYY-MM-DD') })
      message.success('薪资账套已更新'); setEditing(undefined); query.retry()
    } catch (error) { message.error(error instanceof SalaryApiError ? error.message : '更新失败') }
    finally { setSaving(false) }
  }
  const columns = useMemo(() => [
    { title: '账套名称', dataIndex: 'accountName', fixed: 'left' as const, render: (value: string, row: SalaryAccount) => <div><strong>{value}</strong><small className="salary-cell-note">{row.description || '无描述'}</small></div> },
    { title: '适用类型', dataIndex: 'scopeType', render: (value: string) => <Tag>{value}</Tag> },
    { title: '适用范围', dataIndex: 'scopeValues', render: (value: string) => `${scopeValues(value).length} 项` },
    { title: '生效日期', dataIndex: 'effectiveDate' },
    { title: '状态', dataIndex: 'status', render: (value: string) => <Tag color={value === 'ENABLED' ? 'success' : 'default'}>{value === 'ENABLED' ? '启用' : '停用'}</Tag> },
    { title: '操作', fixed: 'right' as const, render: (_: unknown, row: SalaryAccount) => <Space>{canManageItems && <Button type="link"><Link to={`/salary/accounts/${row.id}/items`}>薪资项</Link></Button>}<Button type="link" icon={<EditOutlined />} onClick={() => edit(row)}>编辑</Button></Space> },
  ], [canManageItems])
  return <SalaryShell title="薪资账套" description="管理账套的生效日期、适用范围和启停状态，薪资项进入独立二级页维护。" extra={<Tooltip title="组织/员工候选服务未接入，不允许手填范围 ID。"><Button disabled icon={<PlusOutlined />}>新建账套</Button></Tooltip>}>
    <section className="salary-workspace-card"><div className="salary-toolbar"><Space wrap><Input allowClear prefix={<SearchOutlined />} placeholder="搜索账套" value={keyword} onChange={(event) => setKeyword(event.target.value)} onPressEnter={() => { setPage(1); setSubmittedKeyword(keyword.trim()) }} /><Select allowClear placeholder="状态" value={status} onChange={(value) => { setStatus(value); setPage(1) }} options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /><Button onClick={() => { setPage(1); setSubmittedKeyword(keyword.trim()) }}>查询</Button></Space><Button icon={<ReloadOutlined />} onClick={query.retry} /></div><SalaryState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<SalaryAccount> rowKey={(row) => String(row.id)} dataSource={query.state.data?.records ?? []} columns={columns} pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }} scroll={{ x: 920 }} /></SalaryState></section>
    <Drawer title="编辑薪资账套" width={520} open={Boolean(editing)} onClose={() => setEditing(undefined)} extra={<Popconfirm title="保存后将保留原适用范围，是否继续？" onConfirm={save}><Button type="primary" loading={saving}>保存</Button></Popconfirm>}><Form form={form} layout="vertical"><Form.Item name="accountName" label="账套名称" rules={[{ required: true }]}><Input maxLength={100} /></Form.Item><Form.Item name="description" label="账套描述"><Input.TextArea maxLength={500} rows={3} showCount /></Form.Item><Form.Item name="scopeType" label="适用范围类型"><Select disabled options={['DEPT', 'POSITION', 'LEVEL', 'EMPLOYEE'].map((value) => ({ value, label: value }))} /></Form.Item><Form.Item label="适用范围"><Input disabled value={editing ? `保留原 ${scopeValues(editing.scopeValues).length} 项范围` : ''} /></Form.Item><Form.Item name="effectiveDate" label="生效日期" rules={[{ required: true }]}><DatePicker /></Form.Item><Form.Item name="status" label="状态" rules={[{ required: true }]}><Select options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /></Form.Item></Form></Drawer>
  </SalaryShell>
}
