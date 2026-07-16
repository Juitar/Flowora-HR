import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Card, Empty, Form, Input, Modal, Select, Space, Table, Tag, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useSearchParams } from 'react-router-dom'
import { useAuthStore } from '../../auth/store'
import { accountApi } from '../api'
import type { Account, AccountStatus } from '../types'

const PAGE_SIZE = 20
const statusLabel: Record<AccountStatus, string> = {
  ACTIVE: '正常', LOCKED: '已锁定', DISABLED: '已禁用', PASSWORD_EXPIRED: '待修改密码',
}
const statusColor: Record<AccountStatus, string> = {
  ACTIVE: 'success', LOCKED: 'error', DISABLED: 'default', PASSWORD_EXPIRED: 'warning',
}

function formatTime(value?: string) {
  return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '-'
}

export default function UserManagementPage() {
  const currentUserId = useAuthStore((state) => state.user?.userId)
  const [params, setParams] = useSearchParams()
  const page = Math.max(1, Number(params.get('page')) || 1)
  const status = params.get('status') || undefined
  const keyword = params.get('keyword') || undefined
  const [rows, setRows] = useState<Account[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [resetTarget, setResetTarget] = useState<Account | null>(null)
  const [passwordForm] = Form.useForm<{ password: string; confirmPassword: string }>()

  const updateQuery = (changes: Record<string, string | undefined>) => {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([key, value]) => value ? next.set(key, value) : next.delete(key))
    setParams(next)
  }

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const result = await accountApi.list(page, PAGE_SIZE, status, keyword)
      setRows(result.records)
      setTotal(result.total)
    } catch (cause) {
      setRows([])
      setError(cause instanceof Error ? cause.message : '用户列表加载失败')
    } finally {
      setLoading(false)
    }
  }, [keyword, page, status])

  useEffect(() => { void load() }, [load])

  const command = (account: Account, action: 'unlock' | 'enable' | 'disable') => {
    const actionName = action === 'unlock' ? '解锁' : action === 'enable' ? '启用' : '禁用'
    Modal.confirm({
      title: `确认${actionName}账号？`,
      content: `${account.realName}（${account.employeeNo}）的现有登录会话将失效。`,
      okText: actionName, cancelText: '取消', okButtonProps: { danger: action === 'disable' },
      onOk: async () => {
        try {
          await accountApi[action](account.userId)
          message.success(`${actionName}成功`)
          await load()
        } catch (cause) {
          message.error(cause instanceof Error ? cause.message : `${actionName}失败`)
          throw cause
        }
      },
    })
  }

  const submitReset = async () => {
    if (!resetTarget) return
    const values = await passwordForm.validateFields()
    await accountApi.resetPassword(resetTarget.userId, values.password)
    message.success('密码已重置，目标用户下次登录必须修改密码')
    setResetTarget(null)
    passwordForm.resetFields()
    await load()
  }

  const columns: ColumnsType<Account> = [
    { title: '工号', dataIndex: 'employeeNo' },
    { title: '姓名', dataIndex: 'realName' },
    { title: '联系方式', render: (_, row) => row.email || row.mobile || '-' },
    { title: '状态', dataIndex: 'status', render: (value: AccountStatus) => <Tag color={statusColor[value]}>{statusLabel[value]}</Tag> },
    { title: '失败次数', dataIndex: 'failedLoginCount' },
    { title: '最近登录', dataIndex: 'lastLoginTime', render: formatTime },
    { title: '操作', render: (_, row) => <Space wrap>
      {row.status === 'LOCKED' && <Button size="small" onClick={() => command(row, 'unlock')}>解锁</Button>}
      {row.status === 'DISABLED' && <Button size="small" onClick={() => command(row, 'enable')}>启用</Button>}
      {row.status !== 'DISABLED' && row.userId !== currentUserId && <Button size="small" danger onClick={() => command(row, 'disable')}>禁用</Button>}
      {row.userId !== currentUserId && <Button size="small" onClick={() => { passwordForm.resetFields(); setResetTarget(row) }}>重置密码</Button>}
    </Space> },
  ]

  return <div style={{ display: 'grid', gap: 16 }}>
    <div><Typography.Text type="secondary">USER ADMINISTRATION</Typography.Text><Typography.Title level={2}>用户管理</Typography.Title></div>
    <Card>
      <Space wrap style={{ marginBottom: 16 }}>
        <Input.Search key={keyword ?? ''} allowClear defaultValue={keyword} placeholder="搜索工号或姓名"
          onSearch={(value) => updateQuery({ keyword: value.trim() || undefined, page: '1' })} style={{ width: 240 }} />
        <Select allowClear placeholder="账号状态" value={status} style={{ width: 160 }}
          options={(Object.keys(statusLabel) as AccountStatus[]).map((value) => ({ value, label: statusLabel[value] }))}
          onChange={(value) => updateQuery({ status: value, page: '1' })} />
      </Space>
      {error && <Alert type="error" showIcon message={error} action={<Button onClick={() => void load()}>重试</Button>} style={{ marginBottom: 16 }} />}
      <Table rowKey="userId" columns={columns} dataSource={rows} loading={loading}
        locale={{ emptyText: <Empty description="暂无用户" /> }} pagination={{ current: page, pageSize: PAGE_SIZE,
          total, showSizeChanger: false, onChange: (next) => updateQuery({ page: String(next) }) }} />
    </Card>
    <Modal title={`重置密码${resetTarget ? ` · ${resetTarget.realName}` : ''}`} open={Boolean(resetTarget)}
      okText="确认重置" cancelText="取消" onCancel={() => setResetTarget(null)} onOk={submitReset} destroyOnClose>
      <Alert type="warning" showIcon message="重置后将吊销目标用户的现有会话，并要求下次登录修改密码。" style={{ marginBottom: 16 }} />
      <Form form={passwordForm} layout="vertical">
        <Form.Item name="password" label="新密码" rules={[
          { required: true, message: '请输入新密码' },
          { min: 8, max: 128, message: '密码长度须为 8～128 位' },
          { pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).+$/, message: '须包含大小写字母和数字' },
        ]}><Input.Password autoComplete="new-password" /></Form.Item>
        <Form.Item name="confirmPassword" label="确认新密码" dependencies={['password']} rules={[
          { required: true, message: '请再次输入新密码' },
          ({ getFieldValue }) => ({ validator: (_, value) => value === getFieldValue('password') ? Promise.resolve() : Promise.reject(new Error('两次密码不一致')) }),
        ]}><Input.Password autoComplete="new-password" /></Form.Item>
      </Form>
    </Modal>
  </div>
}
