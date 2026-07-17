import { EditOutlined, PlayCircleOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Drawer, Empty, Form, Input, Modal, Segmented, Skeleton, Space, Switch, Table, Tag, Typography, message } from 'antd'
import type { TableColumnsType } from 'antd'
import dayjs from 'dayjs'
import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuthStore } from '../../auth/store'
import { systemApi, type AuditLog, type Job, type LoginLog, type SystemConfig } from '../api'

type Tab = 'configs' | 'dicts' | 'audit' | 'logins' | 'jobs'

export default function SystemManagementPage() {
  const navigate = useNavigate()
  const canManageTemplates = useAuthStore((state) => state.permissions.includes('notify:template:manage'))
  const canViewSendLogs = useAuthStore((state) => state.permissions.includes('notify:log:view'))
  const [tab, setTab] = useState<Tab>('configs')
  const [configs, setConfigs] = useState<SystemConfig[] | null>(null)
  const [dicts, setDicts] = useState<Awaited<ReturnType<typeof systemApi.dicts>> | null>(null)
  const [audit, setAudit] = useState<AuditLog[] | null>(null)
  const [logins, setLogins] = useState<LoginLog[] | null>(null)
  const [jobs, setJobs] = useState<Job[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [editing, setEditing] = useState<SystemConfig | null>(null)
  const [pendingJobId, setPendingJobId] = useState<string | null>(null)

  const load = useCallback(async () => {
    setError(null)
    try {
      if (tab === 'configs') setConfigs(await systemApi.configs())
      if (tab === 'dicts') setDicts(await systemApi.dicts())
      if (tab === 'audit') setAudit(await systemApi.auditLogs())
      if (tab === 'logins') setLogins(await systemApi.loginLogs())
      if (tab === 'jobs') setJobs(await systemApi.jobs())
    } catch (error) { setError(error instanceof Error ? error.message : '系统数据加载失败') }
  }, [tab])
  useEffect(() => { void load() }, [load])

  const runJob = async (job: Job, action: 'toggle' | 'trigger') => {
    setPendingJobId(job.id)
    try { if (action === 'trigger') await systemApi.triggerJob(job.id); else await systemApi.setJobEnabled(job.id, !job.enabled); await load(); message.success(action === 'trigger' ? '已提交执行，请在任务日志查看结果' : '任务状态已更新') }
    catch (error) { message.error(error instanceof Error ? error.message : '任务操作失败') } finally { setPendingJobId(null) }
  }
  return <main className="system-page"><section className="system-hero glass-card"><div><span>SYSTEM MANAGEMENT</span><Typography.Title level={1}>系统管理</Typography.Title><Typography.Text type="secondary">只展示当前账号已获后端授权的配置、日志与任务能力。</Typography.Text></div></section>{(canManageTemplates || canViewSendLogs) && <Card className="workspace-card" title="通知管理"><Space wrap>{canManageTemplates && <Button onClick={() => navigate('/system/notifications/templates')}>通知模板</Button>}{canViewSendLogs && <Button onClick={() => navigate('/system/notifications/send-logs')}>发送日志</Button>}</Space></Card>}<Segmented value={tab} options={[{ value: 'configs', label: '系统参数' }, { value: 'dicts', label: '数据字典' }, { value: 'audit', label: '审计日志' }, { value: 'logins', label: '登录日志' }, { value: 'jobs', label: '定时任务' }]} onChange={(value) => setTab(value as Tab)} /><Card className="workspace-card" extra={<Button icon={<ReloadOutlined />} onClick={() => void load()}>刷新</Button>}>{error ? <Alert type="error" showIcon message="加载失败" description={error} action={<Button size="small" onClick={() => void load()}>重试</Button>} /> : renderTab(tab, { configs, dicts, audit, logins, jobs, setEditing, pendingJobId, runJob })}</Card><ConfigDrawer config={editing} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); void load() }} /></main>
}

function renderTab(tab: Tab, state: any) {
  if (tab === 'configs') return !state.configs ? <Skeleton active /> : <Table<SystemConfig> rowKey="id" pagination={false} scroll={{ x: 900 }} dataSource={state.configs} columns={[{ title: '配置键', dataIndex: 'configKey' }, { title: '名称', dataIndex: 'configName' }, { title: '分组', dataIndex: 'configGroup' }, { title: '类型', dataIndex: 'valueType', render: (value) => <Tag>{value}</Tag> }, { title: '配置值', dataIndex: 'configValue', ellipsis: true }, { title: '操作', render: (_, row) => row.editable ? <Button type="link" icon={<EditOutlined />} onClick={() => state.setEditing(row)}>编辑</Button> : '--' }]} />
  if (tab === 'dicts') return !state.dicts ? <Skeleton active /> : state.dicts.length ? <Table rowKey="id" pagination={false} dataSource={state.dicts} columns={[{ title: '字典编码', dataIndex: 'dictCode' }, { title: '名称', dataIndex: 'dictName' }, { title: '状态', dataIndex: 'enabled', render: (value) => <Tag color={value ? 'success' : 'default'}>{value ? '启用' : '停用'}</Tag> }, { title: '说明', dataIndex: 'remark' }]} /> : <Empty description="暂无字典" />
  if (tab === 'audit') return !state.audit ? <Skeleton active /> : <Table<AuditLog> rowKey="id" pagination={false} scroll={{ x: 900 }} dataSource={state.audit} columns={[{ title: '操作人', dataIndex: 'operatorName' }, { title: '模块', dataIndex: 'module' }, { title: '操作', dataIndex: 'operation' }, { title: '结果', dataIndex: 'operationStatus', render: (value) => <Tag>{value}</Tag> }, { title: '时间', dataIndex: 'createTime', render: formatTime }]} />
  if (tab === 'logins') return !state.logins ? <Skeleton active /> : <Table<LoginLog> rowKey="id" pagination={false} scroll={{ x: 800 }} dataSource={state.logins} columns={[{ title: '账号', dataIndex: 'employeeNo' }, { title: 'IP', dataIndex: 'loginIp' }, { title: '结果', dataIndex: 'loginResult', render: (value) => <Tag>{value}</Tag> }, { title: '失败原因', dataIndex: 'failReason', ellipsis: true }, { title: '时间', dataIndex: 'loginTime', render: formatTime }]} />
  return !state.jobs ? <Skeleton active /> : <Table<Job> rowKey="id" pagination={false} scroll={{ x: 900 }} dataSource={state.jobs} columns={[{ title: '任务', dataIndex: 'jobName' }, { title: '编码', dataIndex: 'jobCode' }, { title: 'Cron', dataIndex: 'cronExpression' }, { title: '状态', dataIndex: 'enabled', render: (value) => <Tag color={value ? 'success' : 'default'}>{value ? '启用' : '停用'}</Tag> }, { title: '操作', render: (_, job) => <Space><Switch checked={job.enabled} loading={state.pendingJobId === job.id} onChange={() => Modal.confirm({ title: `${job.enabled ? '停用' : '启用'}任务`, content: job.jobName, onOk: () => state.runJob(job, 'toggle') })} /><Button icon={<PlayCircleOutlined />} disabled={!job.enabled} loading={state.pendingJobId === job.id} onClick={() => Modal.confirm({ title: '手动触发任务', content: `${job.jobName} 将在后台执行。`, onOk: () => state.runJob(job, 'trigger') })}>触发</Button></Space> }]} />
}

function ConfigDrawer({ config, onClose, onSaved }: { config: SystemConfig | null; onClose: () => void; onSaved: () => void }) { const [form] = Form.useForm<{ value: string }>(); const [saving, setSaving] = useState(false); useEffect(() => { if (config) form.setFieldsValue({ value: config.configValue }) }, [config, form]); const save = async () => { if (!config) return; const { value } = await form.validateFields(); if (config.valueType === 'JSON') try { JSON.parse(value) } catch { form.setFields([{ name: 'value', errors: ['请输入有效 JSON'] }]); return } setSaving(true); try { await systemApi.updateConfig(config.id, value); message.success('配置已保存'); onSaved() } catch (error) { message.error(error instanceof Error ? error.message : '配置保存失败') } finally { setSaving(false) } }; return <Drawer title={`编辑 ${config?.configName ?? ''}`} open={Boolean(config)} onClose={onClose} width="min(520px, 100vw)" extra={<Button type="primary" loading={saving} onClick={() => void save()}>保存</Button>}><Form form={form} layout="vertical"><Form.Item label="配置值" name="value" rules={[{ required: true, message: '请输入配置值' }]}><Input.TextArea rows={8} /></Form.Item></Form></Drawer> }
function formatTime(value?: string): string { return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '--' }
