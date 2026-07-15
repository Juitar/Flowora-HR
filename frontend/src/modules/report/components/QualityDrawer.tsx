import { useState } from 'react'
import { Button, Drawer, Input, message, Modal, Select, Space, Table, Tag } from 'antd'
import { ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { ReportState } from './ReportState'
import { reportApi, ReportApiError } from '../api/reportApi'
import { useReportQuery } from '../hooks/useReportQuery'
import type { QualityIssue } from '../types/report'

export function QualityDrawer({ month, onClose }: { month: string; onClose: () => void }) {
  const [page, setPage] = useState(1)
  const [domain, setDomain] = useState<string>()
  const [status, setStatus] = useState<string>()
  const [ignoring, setIgnoring] = useState<QualityIssue>()
  const [reason, setReason] = useState('')
  const [saving, setSaving] = useState(false)
  const query = useReportQuery((signal) => reportApi.quality({ month, domain, status, page, size: 20 }, signal), [month, domain, status, page])
  const ignore = async () => {
    if (!ignoring || !reason.trim()) { message.error('请填写忽略原因'); return }
    setSaving(true)
    try { await reportApi.ignoreIssue(ignoring.id, reason.trim()); message.success('质量问题已忽略'); setIgnoring(undefined); setReason(''); query.retry() }
    catch (error) { message.error(error instanceof ReportApiError ? error.message : '操作失败') }
    finally { setSaving(false) }
  }
  return <><Drawer title="数据质量问题" width="min(920px, 92vw)" open onClose={onClose} extra={<Button icon={<ReloadOutlined />} onClick={query.retry} />}><div className="report-drawer-filter"><Space wrap><Select allowClear placeholder="数据域" value={domain} onChange={(value) => { setDomain(value); setPage(1) }} options={['ATTENDANCE', 'SALARY', 'EMPLOYEE', 'ORGANIZATION'].map((value) => ({ value, label: value }))} /><Select allowClear placeholder="问题状态" value={status} onChange={(value) => { setStatus(value); setPage(1) }} options={['OPEN', 'IGNORED', 'RESOLVED'].map((value) => ({ value, label: value }))} /></Space></div><ReportState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<QualityIssue> rowKey={(row) => String(row.id)} dataSource={query.state.data?.records ?? []} columns={[{ title: '严重性', dataIndex: 'severity', render: (value) => <Tag color={value === 'ERROR' ? 'error' : 'warning'}>{value}</Tag> }, { title: '数据域', dataIndex: 'dataDomain' }, { title: '规则', dataIndex: 'ruleCode' }, { title: '问题', dataIndex: 'message', ellipsis: true }, { title: '状态', dataIndex: 'status', render: (value) => <Tag>{value}</Tag> }, { title: '发现时间', dataIndex: 'detectedTime', render: (value) => dayjs(value).format('MM-DD HH:mm') }, { title: '操作', render: (_, row) => row.status === 'OPEN' ? <Button type="link" onClick={() => setIgnoring(row)}>忽略</Button> : '--' }]} pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }} scroll={{ x: 950 }} /></ReportState></Drawer><Modal title="忽略数据质量问题" open={Boolean(ignoring)} onCancel={() => { setIgnoring(undefined); setReason('') }} onOk={ignore} confirmLoading={saving} okText="确认忽略"><p>{ignoring?.message}</p><Input.TextArea rows={4} maxLength={500} showCount placeholder="请填写忽略原因，用于数据治理追溯" value={reason} onChange={(event) => setReason(event.target.value)} /></Modal></>
}
