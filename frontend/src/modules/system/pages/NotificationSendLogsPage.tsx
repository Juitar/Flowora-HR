import { ReloadOutlined, UndoOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Select, Space, Table, Tag } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useAuthStore } from '../../auth/store'
import { systemApi, type NotificationSendLog } from '../api'
import { SystemPageHeader } from './SystemPageHeader'
import { readError, SystemPermissionDenied } from './NotificationTemplatePage'
import { FloworaState, type RemoteStatus } from '../../../shared/components/FloworaState'

const formatTime = (value?: string | null) => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '--'

export default function NotificationSendLogsPage() {
  const allowed = useAuthStore((state) => state.permissions.includes('notify:log:view'))
  const [logs, setLogs] = useState<NotificationSendLog[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [status, setStatus] = useState<string>()
  const [channel, setChannel] = useState<string>()
  const [retryingId, setRetryingId] = useState<string | null>(null)
  const load = useCallback(async () => {
    setError(null)
    try { setLogs(await systemApi.notificationSendLogs()) }
    catch (cause) { setError(readError(cause, '通知发送日志加载失败')) }
  }, [])
  useEffect(() => { if (allowed) void load() }, [allowed, load])
  const filtered = useMemo(() => (logs ?? []).filter((row) => (!status || row.sendStatus === status) && (!channel || row.channel === channel)), [channel, logs, status])
  const retry = async (row: NotificationSendLog) => {
    setRetryingId(row.id)
    try { await systemApi.retryNotificationSendLog(row.id); await load() }
    catch (cause) { setError(readError(cause, '重试通知失败')) }
    finally { setRetryingId(null) }
  }
  if (!allowed) return <SystemPermissionDenied title="通知发送日志" />
  const pageStatus: RemoteStatus = error
    ? 'error'
    : logs === null
      ? 'loading'
      : filtered.length === 0
        ? 'empty'
        : 'success'

  const columns: ColumnsType<NotificationSendLog> = [
    { title: '渠道', dataIndex: 'channel', width: 100, render: (value) => <Tag color={value === 'EMAIL' ? 'blue' : 'green'}>{value}</Tag> },
    { title: '收件人地址', dataIndex: 'targetAddress', width: 200, render: (value) => value || '--' },
    { title: '发送状态', dataIndex: 'sendStatus', width: 110, render: (value) => <Tag color={value === 'SENT' ? 'success' : value === 'FAILED' || value === 'DEAD' ? 'error' : value === 'SKIPPED' ? 'default' : 'processing'}>{value}</Tag> },
    { title: '重试次数', dataIndex: 'retryCount', width: 100 },
    { title: '下次重试', dataIndex: 'nextRetryTime', width: 170, render: formatTime },
    { title: '发送时间', dataIndex: 'sentTime', width: 170, render: formatTime },
    { title: '失败原因', dataIndex: 'errorMessage', ellipsis: true, render: (value) => value || '--' },
    { title: '操作', width: 90, fixed: 'right', render: (_, row) => row.sendStatus === 'FAILED' ? <Button type="link" icon={<UndoOutlined />} loading={retryingId === row.id} onClick={() => void retry(row)}>重试</Button> : '--' },
  ]
  return <main className="system-page">
    <SystemPageHeader title="通知发送日志" description="查看真实邮件投递状态；失败记录可按现有权限重新进入投递队列。" />
    <Card className="workspace-card" extra={<Space><Select allowClear value={status} onChange={setStatus} placeholder="发送状态" options={[...new Set((logs ?? []).map((row) => row.sendStatus))].map((value) => ({ value, label: value }))} /><Select allowClear value={channel} onChange={setChannel} placeholder="渠道" options={[...new Set((logs ?? []).map((row) => row.channel))].map((value) => ({ value, label: value }))} /><Button icon={<ReloadOutlined />} onClick={() => void load()}>刷新</Button></Space>}>
      <FloworaState status={pageStatus} message={error ?? undefined} onRetry={() => void load()} emptyTitle="暂无通知发送日志" emptyVariant="records">
        {logs && <Table rowKey="id" columns={columns} dataSource={filtered} pagination={false} scroll={{ x: 1160 }} />}
      </FloworaState>
    </Card>
  </main>
}
