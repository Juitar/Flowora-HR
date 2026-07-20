import { EditOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Drawer, Form, Input, Select, Space, Switch, Table, Tag, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useCallback, useEffect, useState } from 'react'
import { useAuthStore } from '../../auth/store'
import { ApiError } from '../../../shared/http/client'
import { systemApi, type NotificationChannel, type NotificationTemplate, type NotificationTemplatePayload } from '../api'
import { SystemPageHeader } from './SystemPageHeader'
import { FloworaState, type RemoteStatus } from '../../../shared/components/FloworaState'

const channelOptions: Array<{ value: NotificationChannel; label: string }> = [
  { value: 'IN_APP', label: '站内信' },
  { value: 'EMAIL', label: '邮件' },
  { value: 'ALL', label: '全部渠道' },
]

export default function NotificationTemplatePage() {
  const allowed = useAuthStore((state) => state.permissions.includes('notify:template:manage'))
  const [templates, setTemplates] = useState<NotificationTemplate[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [editing, setEditing] = useState<NotificationTemplate | 'new' | null>(null)
  const load = useCallback(async () => {
    setError(null)
    try { setTemplates(await systemApi.notificationTemplates()) }
    catch (cause) { setError(readError(cause, '通知模板加载失败')) }
  }, [])
  useEffect(() => { if (allowed) void load() }, [allowed, load])

  if (!allowed) return <SystemPermissionDenied title="通知模板" />
  const pageStatus: RemoteStatus = error
    ? 'error'
    : templates === null
      ? 'loading'
      : templates.length === 0
        ? 'empty'
        : 'success'

  const columns: ColumnsType<NotificationTemplate> = [
    { title: '模板编码', dataIndex: 'templateCode', width: 190 },
    { title: '名称', dataIndex: 'templateName', width: 160 },
    { title: '渠道', dataIndex: 'channel', width: 110, render: (value) => <Tag color={value === 'EMAIL' ? 'blue' : value === 'ALL' ? 'purple' : 'green'}>{channelOptions.find((option) => option.value === value)?.label ?? value}</Tag> },
    { title: '标题模板', dataIndex: 'titleTemplate', ellipsis: true },
    { title: '变量 Schema', dataIndex: 'variablesSchema', ellipsis: true, render: (value) => value || '--' },
    { title: '状态', dataIndex: 'enabled', width: 90, render: (value) => <Tag color={value ? 'success' : 'default'}>{value ? '启用' : '停用'}</Tag> },
    { title: '操作', width: 90, fixed: 'right', render: (_, row) => <Button type="link" icon={<EditOutlined />} onClick={() => setEditing(row)}>编辑</Button> },
  ]
  return <main className="system-page">
    <SystemPageHeader title="通知模板" description="维护已确认的站内信与邮件模板，保存后由后续业务通知使用。" />
    <Card className="workspace-card" extra={<Space><Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing('new')}>新增模板</Button><Button icon={<ReloadOutlined />} onClick={() => void load()}>刷新</Button></Space>}>
      <FloworaState status={pageStatus} message={error ?? undefined} onRetry={() => void load()} emptyTitle="暂无通知模板" emptyVariant="config">
        {templates && <Table rowKey="id" columns={columns} dataSource={templates} pagination={false} scroll={{ x: 980 }} />}
      </FloworaState>
    </Card>
    <TemplateDrawer value={editing} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); void load() }} />
  </main>
}

function TemplateDrawer({ value, onClose, onSaved }: { value: NotificationTemplate | 'new' | null; onClose: () => void; onSaved: () => void }) {
  const [form] = Form.useForm<NotificationTemplatePayload>()
  const [saving, setSaving] = useState(false)
  const editing = value !== null && value !== 'new'
  useEffect(() => {
    if (value === 'new') form.setFieldsValue({ channel: 'IN_APP', enabled: true, variablesSchema: '{}' })
    if (editing) form.setFieldsValue(value)
    if (!value) form.resetFields()
  }, [editing, form, value])
  const submit = async () => {
    const payload = await form.validateFields()
    setSaving(true)
    try {
      if (editing) await systemApi.updateNotificationTemplate(value.id, payload)
      else await systemApi.createNotificationTemplate(payload)
      message.success(editing ? '通知模板已更新' : '通知模板已创建')
      onSaved()
    } catch (cause) {
      message.error(readError(cause, '保存通知模板失败'))
    } finally { setSaving(false) }
  }
  return <Drawer title={editing ? '编辑通知模板' : '新增通知模板'} open={value !== null} onClose={onClose} width="min(640px, 100vw)" extra={<Button type="primary" loading={saving} onClick={() => void submit()}>保存</Button>} destroyOnHidden>
    <Form form={form} layout="vertical" preserve={false}>
      <Form.Item name="templateCode" label="模板编码" rules={[{ required: true, message: '请输入模板编码' }]}><Input /></Form.Item>
      <Form.Item name="templateName" label="模板名称" rules={[{ required: true, message: '请输入模板名称' }]}><Input /></Form.Item>
      <Form.Item name="channel" label="渠道" rules={[{ required: true, message: '请选择渠道' }]}><Select options={channelOptions} /></Form.Item>
      <Form.Item name="titleTemplate" label="标题模板" rules={[{ required: true, message: '请输入标题模板' }]}><Input /></Form.Item>
      <Form.Item name="contentTemplate" label="正文模板" rules={[{ required: true, message: '请输入正文模板' }]}><Input.TextArea autoSize={{ minRows: 5, maxRows: 12 }} /></Form.Item>
      <Form.Item name="variablesSchema" label="变量 Schema" rules={[{ validator: async (_, value) => { if (!value) return; try { JSON.parse(value) } catch { throw new Error('变量 Schema 必须是有效 JSON') } } }]}><Input.TextArea autoSize={{ minRows: 4, maxRows: 10 }} /></Form.Item>
      <Form.Item name="enabled" label="启用状态" valuePropName="checked"><Switch checkedChildren="启用" unCheckedChildren="停用" /></Form.Item>
    </Form>
  </Drawer>
}

export function SystemPermissionDenied({ title }: { title: string }) {
  return <main className="system-page"><SystemPageHeader title={title} description="当前账号没有所需权限。" /><Card className="workspace-card"><Alert type="error" showIcon message="无权访问" description="请联系系统管理员分配对应权限后重试。" /></Card></main>
}

export function readError(cause: unknown, fallback: string) {
  if (cause instanceof ApiError && cause.status === 409) return '数据已被其他操作更新，请刷新后重试'
  if (cause instanceof ApiError && cause.status === 403) return '后端拒绝访问，请刷新权限后重试'
  return cause instanceof Error ? cause.message : fallback
}
