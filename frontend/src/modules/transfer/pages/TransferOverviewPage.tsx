import { DownloadOutlined, ExportOutlined, FileAddOutlined, ReloadOutlined, SafetyCertificateOutlined, SendOutlined, SwapOutlined, TeamOutlined, UserDeleteOutlined } from '@ant-design/icons'
import { Button, Select, Space, Table, Tag, message } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { fileApi } from '../../../shared/files/fileApi'
import { transferApi } from '../api'
import { TransferState } from '../TransferState'
import type { ExportTask, TransferQuery } from '../types'
import { useTransferQuery } from '../useTransferQuery'

const types = ['ONBOARDING', 'REGULARIZATION', 'TRANSFER', 'RESIGNATION']
const names: Record<string, string> = { ONBOARDING: '入职', REGULARIZATION: '转正', TRANSFER: '调岗', RESIGNATION: '离职' }

export default function TransferOverviewPage() {
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const [task, setTask] = useState<ExportTask>()
  const queryParams = useMemo<TransferQuery>(() => ({ type: params.get('type') || undefined, status: params.get('status') ? Number(params.get('status')) : undefined, page: Number(params.get('page') ?? 1), size: 20, sortField: 'updateTime', sortOrder: 'DESC' }), [params])
  const query = useTransferQuery((signal) => transferApi.list(queryParams, signal), [params.toString()])
  const records = query.state.data?.records ?? []
  const update = (values: Record<string, string | undefined>) => { const next = new URLSearchParams(params); Object.entries(values).forEach(([key, value]) => value ? next.set(key, value) : next.delete(key)); if (!('page' in values)) next.set('page', '1'); setParams(next) }

  useEffect(() => { if (!task || ['SUCCESS', 'FAILED'].includes(task.status)) return; const timer = window.setInterval(() => transferApi.exportTask(task.taskId).then(setTask).catch(() => undefined), 2000); return () => window.clearInterval(timer) }, [task])

  return <main className="transfer-dashboard">
    <section className="transfer-workspace flow-records" id="flow-records">
      <div className="flow-section-head records-head"><div><h1>人事流程</h1><span>仅展示后端返回且当前用户有权访问的流程数据。</span></div></div>
      <div className="quick-actions">
        <button type="button" onClick={() => navigate('/hr/flows/onboarding/new')}><i className="mint"><FileAddOutlined /></i><strong>发起入职</strong></button>
        <button type="button" onClick={() => navigate('/hr/flows/regularization/new')}><i className="blue"><SafetyCertificateOutlined /></i><strong>发起转正</strong></button>
        <button type="button" onClick={() => navigate('/hr/flows/transfer/new')}><i className="violet"><SwapOutlined /></i><strong>发起调岗</strong></button>
        <button type="button" onClick={() => navigate('/hr/flows/resignation/new')}><i className="peach"><UserDeleteOutlined /></i><strong>发起离职</strong></button>
      </div>
      <div className="transfer-toolbar"><Space wrap><Select allowClear value={queryParams.type} placeholder="流程类型" onChange={(value) => update({ type: value })} options={types.map((value) => ({ value, label: names[value] }))} /><Select allowClear value={queryParams.status} placeholder="流程状态" onChange={(value) => update({ status: value === undefined ? undefined : String(value) })} options={[0, 1, 2, 3, 4, 5, 6, 7].map((value) => ({ value, label: `状态 ${value}` }))} /><Button icon={<ReloadOutlined />} onClick={query.retry}>刷新</Button></Space><Button icon={<ExportOutlined />} onClick={async () => { try { setTask(await transferApi.createExport(queryParams)); message.success('导出任务已创建') } catch (error) { message.error(error instanceof Error ? error.message : '创建导出任务失败') } }}>导出</Button></div>
      <TransferState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table rowKey="processId" dataSource={records} scroll={{ x: 1050 }} pagination={{ current: queryParams.page, pageSize: queryParams.size, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: (page) => update({ page: String(page) }) }} columns={[{ title: '流程单号', dataIndex: 'processNo' }, { title: '类型', dataIndex: 'transferType', render: (value) => names[value] ?? value }, { title: '关联人员', dataIndex: 'targetEmployeeName', render: (value, row) => value ?? row.employeeNo ?? '--' }, { title: '当前节点', dataIndex: 'currentNodeName', render: (value) => value ?? '--' }, { title: '状态', dataIndex: 'statusDesc', render: (value) => <Tag>{value}</Tag> }, { title: '更新时间', dataIndex: 'updateTime' }, { title: '操作', fixed: 'right', render: (_, row) => <Button type="link" onClick={() => navigate(`/hr/flows/${row.processId}`)}>查看详情</Button> }]} /></TransferState>
      {task && <div className="transfer-task"><span>导出任务：{task.status}，共 {task.total} 条</span>{task.status === 'SUCCESS' && task.attachmentId && <Button type="link" icon={<DownloadOutlined />} onClick={async () => window.open(await fileApi.downloadUrl(task.attachmentId!), '_blank', 'noopener,noreferrer')}>下载文件</Button>}</div>}
    </section>
  </main>
}
