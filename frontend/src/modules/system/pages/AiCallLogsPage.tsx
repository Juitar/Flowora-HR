import { FileSearchOutlined, ReloadOutlined } from '@ant-design/icons'
import { Button, DatePicker, Form, Input, Select, Space, Table, Tag, Typography } from 'antd'
import { useCallback, useEffect, useState } from 'react'
import { aiApi, type AiCallLog } from '../../ai/api'
import { FloworaState, type RemoteStatus } from '../../../shared/components/FloworaState'

type Filters = { range?: [import('dayjs').Dayjs, import('dayjs').Dayjs]; userId?: string; module?: string; status?: string }

export default function AiCallLogsPage() {
  const [form] = Form.useForm<Filters>()
  const [rows, setRows] = useState<AiCallLog[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(1)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const load = useCallback(async (nextPage = page) => {
    setLoading(true)
    setError('')
    try {
      const values = form.getFieldsValue()
      const result = await aiApi.callLogs({ page: nextPage, size: 20, userId: values.userId, module: values.module, status: values.status,
        startTime: values.range?.[0]?.startOf('day').format('YYYY-MM-DDTHH:mm:ss'), endTime: values.range?.[1]?.endOf('day').format('YYYY-MM-DDTHH:mm:ss') })
      setRows(result.records); setTotal(result.total); setPage(nextPage)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : '加载日志失败')
    } finally { setLoading(false) }
  }, [form, page])

  useEffect(() => { void load(1) }, [])

  const pageStatus: RemoteStatus = error
    ? 'error'
    : loading && rows.length === 0
      ? 'loading'
      : rows.length === 0
        ? 'empty'
        : 'success'

  return <main className="system-page" aria-label="AI 调用日志">
    <section className="system-center-hero glass-card"><div><Typography.Text className="profile-kicker">AI AUDIT</Typography.Text><Typography.Title level={1}>AI 调用日志</Typography.Title><Typography.Paragraph>查看脱敏后的模型、工具和终态记录。</Typography.Paragraph></div><FileSearchOutlined aria-hidden="true" /></section>
    <Form form={form} layout="inline" onFinish={() => void load(1)}>
      <Form.Item name="range" label="时间"><DatePicker.RangePicker /></Form.Item>
      <Form.Item name="userId" label="用户"><Input inputMode="numeric" placeholder="用户 ID" /></Form.Item>
      <Form.Item name="module" label="模块"><Input allowClear placeholder="attendance" /></Form.Item>
      <Form.Item name="status" label="结果"><Select allowClear style={{ width: 150 }} options={['SUCCESS', 'PARTIAL_SUCCESS', 'FAILED', 'BLOCKED', 'CANCELLED'].map((value) => ({ value, label: value }))} /></Form.Item>
      <Form.Item><Space><Button type="primary" htmlType="submit">查询</Button><Button icon={<ReloadOutlined />} aria-label="重置筛选" onClick={() => { form.resetFields(); void load(1) }} /></Space></Form.Item>
    </Form>
    <FloworaState status={pageStatus} message={error} onRetry={() => void load(1)} emptyTitle="暂无 AI 调用日志" emptyVariant="records">
      <Table<AiCallLog> rowKey="id" loading={loading} dataSource={rows} scroll={{ x: 1100 }} pagination={{ current: page, pageSize: 20, total, onChange: (value) => void load(value) }} columns={[
        { title: '时间', dataIndex: 'createTime', width: 180 }, { title: '请求', dataIndex: 'requestId', ellipsis: true },
        { title: '用户', dataIndex: 'userId', width: 120 }, { title: '页面', dataIndex: 'pageRoute', ellipsis: true },
        { title: '意图', dataIndex: 'intentType', width: 150 }, { title: '工具', dataIndex: 'toolCode', width: 170 },
        { title: '结果', dataIndex: 'status', width: 150, render: (value) => <Tag color={value === 'SUCCESS' ? 'success' : value === 'PARTIAL_SUCCESS' ? 'warning' : 'error'}>{value}</Tag> },
        { title: '耗时', dataIndex: 'latencyMs', width: 100, render: (value) => value == null ? '--' : `${value} ms` },
        { title: '脱敏摘要', dataIndex: 'resultSummary', ellipsis: true },
      ]} />
    </FloworaState>
  </main>
}
