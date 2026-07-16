import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Card, Empty, Input, Modal, Select, Space, Table, Tag, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { ApiError } from '../../../shared/http/client'
import { approvalApi } from '../api'
import type { ProcessOutboxEvent, ProcessOutboxStatus } from '../types'

const PAGE_SIZE = 20
const statuses: ProcessOutboxStatus[] = ['PENDING', 'PROCESSING', 'PUBLISHED', 'FAILED', 'DEAD']
const statusLabel: Record<ProcessOutboxStatus, string> = {
  PENDING: '等待投递', PROCESSING: '投递中', PUBLISHED: '已确认', FAILED: '投递失败', DEAD: '已终止',
}
const statusColor: Record<ProcessOutboxStatus, string> = {
  PENDING: 'processing', PROCESSING: 'warning', PUBLISHED: 'success', FAILED: 'error', DEAD: 'default',
}

function formatTime(value?: string | null) {
  return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '-'
}

export default function ProcessOutboxManagementPage() {
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const page = Math.max(1, Number(params.get('page')) || 1)
  const requestedStatus = params.get('status')
  const status = statuses.includes(requestedStatus as ProcessOutboxStatus)
    ? requestedStatus as ProcessOutboxStatus : undefined
  const eventType = params.get('eventType') || undefined
  const [rows, setRows] = useState<ProcessOutboxEvent[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [retryingId, setRetryingId] = useState<string | null>(null)

  const updateQuery = (changes: Record<string, string | undefined>) => {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([key, value]) => value ? next.set(key, value) : next.delete(key))
    setParams(next)
  }

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const result = await approvalApi.outboxEvents(page, PAGE_SIZE, { status, eventType })
      setRows(result.records)
      setTotal(result.total)
    } catch (cause) {
      setRows([])
      setTotal(0)
      setError(cause instanceof Error ? cause.message : '审批投递事件加载失败')
    } finally {
      setLoading(false)
    }
  }, [eventType, page, status])

  useEffect(() => { void load() }, [load])

  const retry = (event: ProcessOutboxEvent) => {
    Modal.confirm({
      title: '确认人工重投该事件？',
      content: <Space direction="vertical">
        <Typography.Text>事件类型：{event.eventType}</Typography.Text>
        <Typography.Text type="secondary">
          重投会将事件恢复为等待投递并清零自动重试次数，不会修改审批流程、任务或审批人。
        </Typography.Text>
      </Space>,
      okText: '确认重投', cancelText: '取消',
      onOk: async () => {
        setRetryingId(event.id)
        try {
          await approvalApi.retryOutboxEvent(event.id)
          message.success('事件已恢复为等待投递')
          await load()
        } catch (cause) {
          if (cause instanceof ApiError && (cause.status === 404 || cause.status === 409)) {
            message.warning(cause.status === 404 ? '事件已不存在，列表已刷新' : '事件状态已变化，列表已刷新')
            await load()
            return
          }
          message.error(cause instanceof Error ? cause.message : '人工重投失败')
          throw cause
        } finally {
          setRetryingId(null)
        }
      },
    })
  }

  const columns: ColumnsType<ProcessOutboxEvent> = [
    { title: '事件', width: 260, render: (_, row) => <Space direction="vertical" size={0}>
      <Typography.Text strong>{row.eventType}</Typography.Text>
      <Typography.Text type="secondary" copyable={{ text: row.eventId }}>{row.eventId}</Typography.Text>
    </Space> },
    { title: '聚合对象', width: 190, render: (_, row) => <Space direction="vertical" size={0}>
      <Typography.Text>{row.aggregateType}</Typography.Text>
      <Typography.Text type="secondary">{row.aggregateId}</Typography.Text>
    </Space> },
    { title: '状态', dataIndex: 'status', width: 110, render: (value: ProcessOutboxStatus) =>
      <Tag color={statusColor[value]}>{statusLabel[value]}</Tag> },
    { title: '操作', width: 100, render: (_, row) =>
      (row.status === 'FAILED' || row.status === 'DEAD')
        ? <Button size="small" type="primary" loading={retryingId === row.id} onClick={() => retry(row)}>重投</Button>
        : <Typography.Text type="secondary">不可重投</Typography.Text> },
    { title: '自动重试', dataIndex: 'retryCount', width: 90 },
    { title: '下次重试', dataIndex: 'nextRetryTime', width: 170, render: formatTime },
    { title: '错误类型', dataIndex: 'errorType', width: 150, render: (value?: string | null) => value || '-' },
    { title: '人工重投', width: 190, render: (_, row) => <Space direction="vertical" size={0}>
      <Typography.Text>{row.manualRetryCount} 次</Typography.Text>
      <Typography.Text type="secondary">
        {row.lastManualRetryBy ? `操作人 ${row.lastManualRetryBy} · ${formatTime(row.lastManualRetryAt)}` : '尚未人工重投'}
      </Typography.Text>
    </Space> },
    { title: '更新时间', dataIndex: 'updateTime', width: 170, render: formatTime },
  ]

  return <div style={{ display: 'grid', gap: 16, minWidth: 0 }}>
    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 16 }}>
      <div><Typography.Text type="secondary">APPROVAL DELIVERY OPERATIONS</Typography.Text>
        <Typography.Title level={2}>审批投递运维</Typography.Title></div>
      <Button style={{ flexShrink: 0 }} onClick={() => navigate('/approvals')}>返回审批中心</Button>
    </div>
    <Alert type="info" showIcon message="仅展示投递元数据"
      description="页面不返回事件负载、租约令牌或锁定截止时间。人工重投不会改变审批流程、任务状态或审批人。" />
    <Card style={{ minWidth: 0 }}>
      <Space wrap style={{ marginBottom: 16 }}>
        <Select allowClear placeholder="投递状态" value={status} style={{ width: 150 }}
          options={statuses.map((value) => ({ value, label: statusLabel[value] }))}
          onChange={(value) => updateQuery({ status: value, page: '1' })} />
        <Input.Search key={eventType ?? ''} allowClear defaultValue={eventType} placeholder="精确事件类型"
          maxLength={64} onSearch={(value) => updateQuery({ eventType: value.trim() || undefined, page: '1' })}
          style={{ width: 260 }} />
      </Space>
      {error && <Alert type="error" showIcon message="审批投递事件加载失败" description={error}
        action={<Button onClick={() => void load()}>重试</Button>} style={{ marginBottom: 16 }} />}
      <Table rowKey="id" columns={columns} dataSource={rows} loading={loading} scroll={{ x: 1450 }}
        locale={{ emptyText: <Empty description="暂无投递事件" /> }}
        pagination={{ current: page, pageSize: PAGE_SIZE, total, showSizeChanger: false,
          onChange: (next) => updateQuery({ page: String(next) }) }} />
    </Card>
  </div>
}
