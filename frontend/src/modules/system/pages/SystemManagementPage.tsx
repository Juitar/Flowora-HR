import { EditOutlined, FileTextOutlined, PlayCircleOutlined, PlusOutlined, ReloadOutlined, UnorderedListOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Descriptions, Drawer, Form, Input, InputNumber, Modal, Skeleton, Space, Switch, Table, Tag, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { useCallback, useEffect, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { SystemHeader } from './UserManagementPage'
import { FloworaState, type RemoteStatus } from '../../../shared/components/FloworaState'
import { systemApi, type AuditLog, type DictItem, type DictItemPayload, type DictType, type DictTypePayload, type Job, type JobLog, type LoginLog, type SystemConfig } from '../api'
import EmptyNoConfig from '../../../assets/illustrations/empties/empty-no-config.svg?react'
import EmptyNoData from '../../../assets/illustrations/empties/empty-no-data.svg?react'
import EmptyNoRecords from '../../../assets/illustrations/empties/empty-no-records.svg?react'

type Tab = 'configs' | 'dicts' | 'audit' | 'logins' | 'jobs'

export default function SystemManagementPage() {
  const location = useLocation()
  const tabByPath: Record<string, Tab> = { '/system/configs': 'configs', '/system/dictionaries': 'dicts', '/system/audit-logs': 'audit', '/system/login-logs': 'logins', '/system/jobs': 'jobs' }
  const activeTab = tabByPath[location.pathname] ?? 'configs'
  const [tab, setTab] = useState<Tab>(activeTab)
  const [configs, setConfigs] = useState<SystemConfig[] | null>(null)
  const [dicts, setDicts] = useState<DictType[] | null>(null)
  const [audit, setAudit] = useState<AuditLog[] | null>(null)
  const [logins, setLogins] = useState<LoginLog[] | null>(null)
  const [jobs, setJobs] = useState<Job[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [editingConfig, setEditingConfig] = useState<SystemConfig | null>(null)
  const [editingDict, setEditingDict] = useState<DictType | 'new' | null>(null)
  const [itemsDict, setItemsDict] = useState<DictType | null>(null)
  const [logsJob, setLogsJob] = useState<Job | null>(null)
  const [auditDetail, setAuditDetail] = useState<AuditLog | null>(null)
  const [loginDetail, setLoginDetail] = useState<LoginLog | null>(null)
  const [pendingJobId, setPendingJobId] = useState<string | null>(null)

  const getTabState = () => {
    switch (tab) {
      case 'configs':
        return { data: configs, title: '暂无系统参数', desc: '当前账号未获取到可查看的参数配置。', variant: 'config' as const }
      case 'dicts':
        return { data: dicts, title: '暂无数据字典', desc: '可以通过右上角新增字典。', variant: 'data' as const }
      case 'audit':
        return { data: audit, title: '暂无审计记录', desc: '后续系统操作会在这里留下审计记录。', variant: 'records' as const }
      case 'logins':
        return { data: logins, title: '暂无登录记录', desc: '当前查询范围内没有登录记录。', variant: 'records' as const }
      case 'jobs':
        return { data: jobs, title: '暂无定时任务', desc: '尚未配置需要自动执行的系统作业。', variant: 'config' as const }
    }
  }

  const tabState = getTabState()
  const tabStatus: RemoteStatus = error
    ? 'error'
    : tabState.data === null
      ? 'loading'
      : tabState.data.length === 0
        ? 'empty'
        : 'success'

  useEffect(() => { setTab(activeTab) }, [activeTab])

  const load = useCallback(async () => {
    setError(null)
    try {
      if (tab === 'configs') setConfigs(await systemApi.configs())
      if (tab === 'dicts') setDicts(await systemApi.dicts())
      if (tab === 'audit') setAudit(await systemApi.auditLogs())
      if (tab === 'logins') setLogins(await systemApi.loginLogs())
      if (tab === 'jobs') setJobs(await systemApi.jobs())
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : '系统数据加载失败')
    }
  }, [tab])

  useEffect(() => { void load() }, [load])

  const runJob = async (job: Job, action: 'toggle' | 'trigger') => {
    setPendingJobId(job.id)
    try {
      if (action === 'trigger') await systemApi.triggerJob(job.id)
      else await systemApi.setJobEnabled(job.id, !job.enabled)
      await load()
      message.success(action === 'trigger' ? '已提交执行，请在任务日志查看结果' : '任务状态已更新')
    } catch (cause) {
      message.error(cause instanceof Error ? cause.message : '任务操作失败')
    } finally {
      setPendingJobId(null)
    }
  }
  const extra = <Space>
    {tab === 'dicts' && <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditingDict('new')}>新增字典</Button>}
    <Button icon={<ReloadOutlined />} onClick={() => void load()}>刷新</Button>
  </Space>

  return <main className="system-page">
    <SystemHeader title={{ configs: '系统参数', dicts: '数据字典', audit: '审计日志', logins: '登录日志', jobs: '定时任务' }[tab]} description="该工作页仅调用已确认的系统管理接口，筛选与详情由后端数据决定。" />
    <Card className="workspace-card" extra={extra}>
      <FloworaState
        status={tabStatus}
        message={error ?? undefined}
        onRetry={() => void load()}
        emptyTitle={tabState.title}
        emptyDescription={tabState.desc}
        emptyVariant={tabState.variant}
      >
        {renderTab(tab, { configs, dicts, audit, logins, jobs, setEditingConfig, setEditingDict, setItemsDict, setLogsJob, setAuditDetail, setLoginDetail, pendingJobId, runJob })}
      </FloworaState>
    </Card>
    <ConfigDrawer config={editingConfig} onClose={() => setEditingConfig(null)} onSaved={() => { setEditingConfig(null); void load() }} />
    <DictDrawer dictionary={editingDict} onClose={() => setEditingDict(null)} onSaved={() => { setEditingDict(null); void load() }} />
    <DictItemsDrawer dictionary={itemsDict} onClose={() => setItemsDict(null)} />
    <JobLogsDrawer job={logsJob} onClose={() => setLogsJob(null)} />
    <LogDetailDrawer audit={auditDetail} login={loginDetail} onClose={() => { setAuditDetail(null); setLoginDetail(null) }} />
  </main>
}

function renderTab(tab: Tab, state: {
  configs: SystemConfig[] | null; dicts: DictType[] | null; audit: AuditLog[] | null; logins: LoginLog[] | null; jobs: Job[] | null
  setEditingConfig: (value: SystemConfig) => void; setEditingDict: (value: DictType) => void; setItemsDict: (value: DictType) => void; setLogsJob: (value: Job) => void; setAuditDetail: (value: AuditLog) => void; setLoginDetail: (value: LoginLog) => void
  pendingJobId: string | null; runJob: (job: Job, action: 'toggle' | 'trigger') => Promise<void>
}) {
  if (tab === 'configs') return !state.configs ? <Skeleton active /> : <Table<SystemConfig> rowKey="id" pagination={false} scroll={{ x: 900 }} dataSource={state.configs} locale={{ emptyText: <SystemEmptyState variant="config" title="暂无系统参数" description="当前账号未获取到可查看的参数配置。" /> }} columns={[{ title: '配置键', dataIndex: 'configKey' }, { title: '名称', dataIndex: 'configName' }, { title: '分组', dataIndex: 'configGroup' }, { title: '类型', dataIndex: 'valueType', render: (value) => <Tag>{value}</Tag> }, { title: '配置值', dataIndex: 'configValue', ellipsis: true }, { title: '操作', render: (_, row) => row.editable ? <Button type="link" icon={<EditOutlined />} onClick={() => state.setEditingConfig(row)}>编辑</Button> : '--' }]} />
  if (tab === 'dicts') return !state.dicts ? <Skeleton active /> : <Table<DictType> rowKey="id" pagination={false} scroll={{ x: 760 }} dataSource={state.dicts} locale={{ emptyText: <SystemEmptyState variant="data" title="暂无数据字典" description="可以通过右上角新增字典。" /> }} columns={[{ title: '字典编码', dataIndex: 'dictCode' }, { title: '名称', dataIndex: 'dictName' }, { title: '状态', dataIndex: 'enabled', render: (value) => <Tag color={value ? 'success' : 'default'}>{value ? '启用' : '停用'}</Tag> }, { title: '说明', dataIndex: 'remark', ellipsis: true }, { title: '操作', render: (_, dictionary) => <Space><Button type="link" icon={<UnorderedListOutlined />} onClick={() => state.setItemsDict(dictionary)}>字典项</Button><Button type="link" icon={<EditOutlined />} onClick={() => state.setEditingDict(dictionary)}>编辑</Button></Space> }]} />
  if (tab === 'audit') return !state.audit ? <Skeleton active /> : <Table<AuditLog> rowKey="id" pagination={false} scroll={{ x: 900 }} dataSource={state.audit} onRow={(record) => ({ onClick: () => state.setAuditDetail(record), className: 'table-clickable-row' })} locale={{ emptyText: <SystemEmptyState variant="records" title="暂无审计记录" description="后续系统操作会在这里留下审计记录。" /> }} columns={[{ title: '操作人', dataIndex: 'operatorName' }, { title: '模块', dataIndex: 'module' }, { title: '操作', dataIndex: 'operation' }, { title: '结果', dataIndex: 'operationStatus', render: (value) => <Tag>{value}</Tag> }, { title: 'IP', dataIndex: 'clientIp' }, { title: '时间', dataIndex: 'createTime', render: formatTime }]} />
  if (tab === 'logins') return !state.logins ? <Skeleton active /> : <Table<LoginLog> rowKey="id" pagination={false} scroll={{ x: 800 }} dataSource={state.logins} onRow={(record) => ({ onClick: () => state.setLoginDetail(record), className: 'table-clickable-row' })} locale={{ emptyText: <SystemEmptyState variant="records" title="暂无登录记录" description="当前查询范围内没有登录记录。" /> }} columns={[{ title: '账号', dataIndex: 'employeeNo' }, { title: 'IP', dataIndex: 'loginIp' }, { title: '结果', dataIndex: 'loginResult', render: (value) => <Tag>{value}</Tag> }, { title: '失败原因', dataIndex: 'failReason', ellipsis: true }, { title: '时间', dataIndex: 'loginTime', render: formatTime }]} />
  return !state.jobs ? <Skeleton active /> : <Table<Job> rowKey="id" pagination={false} scroll={{ x: 960 }} dataSource={state.jobs} locale={{ emptyText: <SystemEmptyState variant="config" title="暂无定时任务" description="尚未配置需要自动执行的系统作业。" /> }} columns={[{ title: '任务', dataIndex: 'jobName' }, { title: '编码', dataIndex: 'jobCode' }, { title: 'Cron', dataIndex: 'cronExpression' }, { title: '状态', dataIndex: 'enabled', render: (value) => <Tag color={value ? 'success' : 'default'}>{value ? '启用' : '停用'}</Tag> }, { title: '操作', render: (_, job) => <Space><Switch checked={job.enabled} loading={state.pendingJobId === job.id} onChange={() => Modal.confirm({ title: `${job.enabled ? '停用' : '启用'}任务`, content: job.jobName, onOk: () => state.runJob(job, 'toggle') })} /><Button icon={<PlayCircleOutlined />} disabled={!job.enabled} loading={state.pendingJobId === job.id} onClick={() => Modal.confirm({ title: '手动触发任务', content: `${job.jobName} 将在后台执行。`, onOk: () => state.runJob(job, 'trigger') })}>触发</Button><Button icon={<FileTextOutlined />} onClick={() => state.setLogsJob(job)}>日志</Button></Space> }]} />
}

function SystemEmptyState({ variant, title, description }: { variant: 'config' | 'data' | 'records'; title: string; description: string }) {
  const Illustration = variant === 'config' ? EmptyNoConfig : variant === 'records' ? EmptyNoRecords : EmptyNoData
  return <div className="system-empty-state"><Illustration aria-hidden="true" /><Typography.Text strong>{title}</Typography.Text><Typography.Text type="secondary">{description}</Typography.Text></div>
}

function ConfigDrawer({ config, onClose, onSaved }: { config: SystemConfig | null; onClose: () => void; onSaved: () => void }) {
  const [form] = Form.useForm<{ value: string }>(); const [saving, setSaving] = useState(false)
  useEffect(() => { if (config) form.setFieldsValue({ value: config.configValue }) }, [config, form])
  const save = async () => { if (!config) return; const { value } = await form.validateFields(); if (config.valueType === 'JSON') try { JSON.parse(value) } catch { form.setFields([{ name: 'value', errors: ['请输入有效 JSON'] }]); return } setSaving(true); try { await systemApi.updateConfig(config.id, value); message.success('配置已保存'); onSaved() } catch (cause) { message.error(cause instanceof Error ? cause.message : '配置保存失败') } finally { setSaving(false) } }
  return <Drawer title={`编辑 ${config?.configName ?? ''}`} open={Boolean(config)} onClose={onClose} width="min(520px, 100vw)" extra={<Button type="primary" loading={saving} onClick={() => void save()}>保存</Button>}><Form form={form} layout="vertical"><Form.Item label="配置值" name="value" rules={[{ required: true, message: '请输入配置值' }]}><Input.TextArea rows={8} /></Form.Item></Form></Drawer>
}

function DictDrawer({ dictionary, onClose, onSaved }: { dictionary: DictType | 'new' | null; onClose: () => void; onSaved: () => void }) {
  const [form] = Form.useForm<DictTypePayload>(); const [saving, setSaving] = useState(false); const editing = dictionary !== 'new'
  useEffect(() => { if (dictionary && dictionary !== 'new') form.setFieldsValue(dictionary); else form.resetFields() }, [dictionary, form])
  const save = async () => { const value = await form.validateFields(); setSaving(true); try { if (editing && dictionary) await systemApi.updateDict(dictionary.id, value); else await systemApi.createDict(value); message.success(editing ? '字典已更新' : '字典已创建'); onSaved() } catch (cause) { message.error(cause instanceof Error ? cause.message : '字典保存失败') } finally { setSaving(false) } }
  return <Drawer title={editing ? '编辑字典' : '新增字典'} open={Boolean(dictionary)} onClose={onClose} width="min(520px, 100vw)" extra={<Button type="primary" loading={saving} onClick={() => void save()}>保存</Button>}><Form form={form} layout="vertical" initialValues={{ enabled: true }}><Form.Item label="字典编码" name="dictCode" rules={[{ required: true, message: '请输入字典编码' }]}><Input disabled={editing} /></Form.Item><Form.Item label="字典名称" name="dictName" rules={[{ required: true, message: '请输入字典名称' }]}><Input /></Form.Item><Form.Item label="启用" name="enabled" valuePropName="checked"><Switch /></Form.Item><Form.Item label="说明" name="remark"><Input.TextArea rows={3} /></Form.Item></Form></Drawer>
}

function DictItemsDrawer({ dictionary, onClose }: { dictionary: DictType | null; onClose: () => void }) {
  const [items, setItems] = useState<DictItem[] | null>(null); const [error, setError] = useState<string | null>(null); const [editing, setEditing] = useState<DictItem | 'new' | null>(null)
  const load = useCallback(async () => { if (!dictionary) return; setItems(null); setError(null); try { setItems(await systemApi.dictItems(dictionary.dictCode)) } catch (cause) { setError(cause instanceof Error ? cause.message : '字典项加载失败') } }, [dictionary])
  useEffect(() => { void load() }, [load])
  return <Drawer title={`${dictionary?.dictName ?? ''} - 字典项`} open={Boolean(dictionary)} onClose={onClose} width="min(760px, 100vw)" extra={<Space><Button icon={<ReloadOutlined />} onClick={() => void load()}>刷新</Button><Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing('new')}>新增字典项</Button></Space>}>
    {error ? <Alert type="error" showIcon message="加载失败" description={error} action={<Button size="small" onClick={() => void load()}>重试</Button>} /> : !items ? <Skeleton active /> : <Table<DictItem> rowKey="id" pagination={false} scroll={{ x: 700 }} dataSource={items} locale={{ emptyText: <SystemEmptyState variant="records" title="暂无启用字典项" description="可以新增字典项，或检查该字典项的启用状态。" /> }} columns={[{ title: '名称', dataIndex: 'itemLabel' }, { title: '值', dataIndex: 'itemValue' }, { title: '排序', dataIndex: 'sortOrder' }, { title: '状态', dataIndex: 'enabled', render: (value) => <Tag color={value ? 'success' : 'default'}>{value ? '启用' : '停用'}</Tag> }, { title: '操作', render: (_, item) => <Button type="link" icon={<EditOutlined />} onClick={() => setEditing(item)}>编辑</Button> }]} />}
    <DictItemModal dictionary={dictionary} item={editing} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); void load() }} />
  </Drawer>
}

function DictItemModal({ dictionary, item, onClose, onSaved }: { dictionary: DictType | null; item: DictItem | 'new' | null; onClose: () => void; onSaved: () => void }) {
  const [form] = Form.useForm<DictItemPayload>(); const [saving, setSaving] = useState(false); const editing = item !== 'new'
  useEffect(() => { if (item && item !== 'new') form.setFieldsValue(item); else form.resetFields() }, [item, form])
  const save = async () => { if (!dictionary) return; const value = await form.validateFields(); setSaving(true); try { if (editing && item) await systemApi.updateDictItem(item.id, value); else await systemApi.createDictItem(dictionary.id, value); message.success(editing ? '字典项已更新' : '字典项已创建'); onSaved() } catch (cause) { message.error(cause instanceof Error ? cause.message : '字典项保存失败') } finally { setSaving(false) } }
  return <Modal title={editing ? '编辑字典项' : '新增字典项'} open={Boolean(item)} onCancel={onClose} onOk={() => void save()} confirmLoading={saving} destroyOnHidden><Form form={form} layout="vertical" initialValues={{ enabled: true, sortOrder: 0 }}><Form.Item label="名称" name="itemLabel" rules={[{ required: true, message: '请输入名称' }]}><Input /></Form.Item><Form.Item label="值" name="itemValue" rules={[{ required: true, message: '请输入值' }]}><Input /></Form.Item><Form.Item label="排序" name="sortOrder" rules={[{ required: true, message: '请输入排序值' }]}><InputNumber min={0} precision={0} className="full-width" /></Form.Item><Form.Item label="启用" name="enabled" valuePropName="checked"><Switch /></Form.Item><Form.Item label="说明" name="remark"><Input.TextArea rows={3} /></Form.Item></Form></Modal>
}

function JobLogsDrawer({ job, onClose }: { job: Job | null; onClose: () => void }) {
  const [logs, setLogs] = useState<JobLog[] | null>(null); const [error, setError] = useState<string | null>(null)
  const load = useCallback(async () => { if (!job) return; setLogs(null); setError(null); try { setLogs((await systemApi.jobLogs()).filter((item) => item.jobId === job.id)) } catch (cause) { setError(cause instanceof Error ? cause.message : '任务日志加载失败') } }, [job])
  useEffect(() => { void load() }, [load])
  return <Drawer title={`${job?.jobName ?? ''} - 任务日志`} open={Boolean(job)} onClose={onClose} width="min(900px, 100vw)" extra={<Button icon={<ReloadOutlined />} onClick={() => void load()}>刷新</Button>}>
    {error ? <Alert type="error" showIcon message="加载失败" description={error} action={<Button size="small" onClick={() => void load()}>重试</Button>} /> : !logs ? <Skeleton active /> : <Table<JobLog> rowKey="id" pagination={false} scroll={{ x: 860 }} dataSource={logs} locale={{ emptyText: <SystemEmptyState variant="records" title="暂无任务日志" description="任务被自动或手动触发后，执行结果会显示在这里。" /> }} columns={[{ title: '触发方式', dataIndex: 'triggerType' }, { title: '开始时间', dataIndex: 'startTime', render: formatTime }, { title: '结束时间', dataIndex: 'endTime', render: formatTime }, { title: '耗时(ms)', dataIndex: 'durationMs' }, { title: '结果', dataIndex: 'executeStatus', render: (value) => <Tag color={value === 'SUCCESS' ? 'success' : value === 'FAILED' ? 'error' : 'processing'}>{value}</Tag> }, { title: '错误信息', dataIndex: 'errorMessage', ellipsis: true }]} />}
  </Drawer>
}

function LogDetailDrawer({ audit, login, onClose }: { audit: AuditLog | null; login: LoginLog | null; onClose: () => void }) {
  const source = audit ?? login
  const isAudit = Boolean(audit)
  const items = isAudit && audit ? [
    { key: 'operator', label: '操作人', children: audit.operatorName ?? '--' }, { key: 'module', label: '模块', children: audit.module ?? '--' }, { key: 'operation', label: '操作', children: audit.operation ?? '--' }, { key: 'type', label: '业务类型', children: audit.businessType ?? '--' }, { key: 'status', label: '结果', children: audit.operationStatus ?? '--' }, { key: 'ip', label: 'IP', children: audit.clientIp ?? '--' }, { key: 'time', label: '时间', children: formatTime(audit.createTime) }, { key: 'error', label: '错误信息', children: audit.errorMessage ?? '--' },
  ] : login ? [
    { key: 'employee', label: '账号', children: login.employeeNo ?? '--' }, { key: 'ip', label: 'IP', children: login.loginIp ?? '--' }, { key: 'result', label: '结果', children: login.loginResult ?? '--' }, { key: 'time', label: '时间', children: formatTime(login.loginTime) }, { key: 'reason', label: '失败原因', children: login.failReason ?? '--' }, { key: 'agent', label: '客户端', children: login.userAgent ?? '--' },
  ] : []
  return <Drawer title={isAudit ? '审计记录详情' : '登录记录详情'} open={Boolean(source)} onClose={onClose} width="min(520px, 100vw)"><Descriptions column={1} items={items} /></Drawer>
}

function formatTime(value?: string): string { return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '--' }
