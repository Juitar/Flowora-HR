import { useMemo, useState } from 'react'
import { Alert, Button, DatePicker, Drawer, Form, Input, message, Popconfirm, Select, Space, Table, Tag } from 'antd'
import { EditOutlined, PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import dayjs, { type Dayjs } from 'dayjs'
import { Link } from 'react-router-dom'
import { SalaryShell } from '../components/SalaryShell'
import { SalaryState } from '../components/SalaryState'
import { salaryApi, SalaryApiError } from '../api/salaryApi'
import { useSalaryQuery } from '../hooks/useSalaryQuery'
import type { Identifier, SalaryAccount } from '../types/salary'
import { useAuthStore } from '../../auth/store'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'
import { SalaryScopeSelect } from '../components/SalaryScopeSelect'

interface AccountFormValues { accountName: string; description?: string; scopeType: string; scopeValues: Identifier[]; effectiveDate: Dayjs; status: string }

export default function SalaryAccountsPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canManageItems = hasAnySalaryPermission(permissions, salaryPermissions.itemManage)
  const [page, setPage] = useState(1)
  const [keyword, setKeyword] = useState('')
  const [submittedKeyword, setSubmittedKeyword] = useState('')
  const [status, setStatus] = useState<string>()
  const [editing, setEditing] = useState<SalaryAccount>()
  const [drawerOpen, setDrawerOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<AccountFormValues>()
  const query = useSalaryQuery((signal) => salaryApi.accounts({ page, size: 20, status, keyword: submittedKeyword || undefined }, signal), [page, status, submittedKeyword])
  const edit = (row: SalaryAccount) => { setEditing(row); form.setFieldsValue({ accountName: row.accountName, description: row.description ?? '', scopeType: row.scopeType, scopeValues: row.scopeValues, effectiveDate: dayjs(row.effectiveDate), status: row.status }); setDrawerOpen(true) }
  const create = () => { setEditing(undefined); form.resetFields(); form.setFieldsValue({ scopeType: 'DEPT', scopeValues: [], effectiveDate: dayjs(), status: 'ENABLED' } as Partial<AccountFormValues>); setDrawerOpen(true) }
  const save = async () => {
    const values = await form.validateFields()
    setSaving(true)
    try {
      const payload = { ...values, description: values.description || null, scopeValues: values.scopeValues, effectiveDate: values.effectiveDate.format('YYYY-MM-DD') }
      if (editing) await salaryApi.updateAccount(editing.id, payload); else await salaryApi.createAccount(payload)
      message.success(editing ? '薪资账套已更新' : '薪资账套已创建'); setDrawerOpen(false); setEditing(undefined); query.retry()
    } catch (error) { message.error(error instanceof SalaryApiError ? error.message : '更新失败') }
    finally { setSaving(false) }
  }
  const columns = useMemo(() => [
    { title: '账套名称', dataIndex: 'accountName', fixed: 'left' as const, render: (value: string, row: SalaryAccount) => <div><strong>{value}</strong><small className="salary-cell-note">{row.description || '无描述'}</small></div> },
    { title: '适用类型', dataIndex: 'scopeType', render: (value: string) => <Tag>{{ DEPT: '指定部门', EMPLOYEE: '指定员工', POSITION: '指定岗位', JOB_LEVEL: '指定职级' }[value] ?? '其他范围'}</Tag> },
    { title: '适用范围', dataIndex: 'scopeValues', render: (value: string[]) => value.length ? `${value.length} 项` : <Tag color="warning">范围待修复</Tag> },
    { title: '生效日期', dataIndex: 'effectiveDate' },
    { title: '状态', dataIndex: 'status', render: (value: string) => <Tag color={value === 'ENABLED' ? 'success' : 'default'}>{value === 'ENABLED' ? '启用' : '停用'}</Tag> },
    { title: '操作', fixed: 'right' as const, render: (_: unknown, row: SalaryAccount) => <Space>{canManageItems && <Button type="link"><Link to={`/salary/accounts/${row.id}/items`}>薪资项</Link></Button>}<Button type="link" icon={<EditOutlined />} onClick={() => edit(row)}>编辑</Button></Space> },
  ], [canManageItems])
  const scopeType = Form.useWatch('scopeType', form)
  const supportedScope = scopeType === 'DEPT' || scopeType === 'EMPLOYEE'
  return <SalaryShell title="薪资账套" description="管理账套的生效日期、适用范围和启停状态，薪资项进入独立二级页维护。" extra={<Button type="primary" icon={<PlusOutlined />} onClick={create}>新建账套</Button>}>
    <section className="salary-workspace-card"><div className="salary-toolbar"><Space wrap><Input allowClear prefix={<SearchOutlined />} placeholder="搜索账套" value={keyword} onChange={(event) => setKeyword(event.target.value)} onPressEnter={() => { setPage(1); setSubmittedKeyword(keyword.trim()) }} /><Select allowClear placeholder="状态" value={status} onChange={(value) => { setStatus(value); setPage(1) }} options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /><Button onClick={() => { setPage(1); setSubmittedKeyword(keyword.trim()) }}>查询</Button></Space><Button icon={<ReloadOutlined />} onClick={query.retry} /></div><SalaryState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<SalaryAccount> rowKey={(row) => String(row.id)} dataSource={query.state.data?.records ?? []} columns={columns} pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }} scroll={{ x: 920 }} /></SalaryState></section>
    <Drawer title={editing ? '编辑薪资账套' : '新建薪资账套'} width={560} open={drawerOpen} onClose={() => { setDrawerOpen(false); setEditing(undefined) }} extra={<Popconfirm title="确认保存当前账套配置？" onConfirm={save}><Button type="primary" loading={saving} disabled={!supportedScope}>保存</Button></Popconfirm>}><Form form={form} layout="vertical"><Form.Item name="accountName" label="账套名称" rules={[{ required: true }]}><Input maxLength={100} /></Form.Item><Form.Item name="description" label="账套描述"><Input.TextArea maxLength={500} rows={3} showCount /></Form.Item><Form.Item name="scopeType" label="适用范围类型" rules={[{ required: true }]}><Select disabled={Boolean(editing && !['DEPT', 'EMPLOYEE'].includes(editing.scopeType))} onChange={() => form.setFieldValue('scopeValues', [])} options={[{ value: 'DEPT', label: '指定部门' }, { value: 'EMPLOYEE', label: '指定员工' }]} /></Form.Item>{supportedScope ? <Form.Item name="scopeValues" label="适用范围" rules={[{ required: true, type: 'array', min: 1, message: '至少选择一项适用范围' }]}><SalaryScopeSelect kind={scopeType as 'DEPT' | 'EMPLOYEE'} /></Form.Item> : <Alert showIcon type="warning" message="当前历史账套使用岗位或职级范围" description="现有候选合同尚不支持安全编辑该范围；本页不会要求手填 ID。" />}<Form.Item name="effectiveDate" label="生效日期" rules={[{ required: true }]}><DatePicker /></Form.Item><Form.Item name="status" label="状态" rules={[{ required: true }]}><Select options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /></Form.Item></Form></Drawer>
  </SalaryShell>
}
