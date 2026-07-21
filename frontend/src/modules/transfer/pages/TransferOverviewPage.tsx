import { DownloadOutlined, ExportOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, Button, Select, Space, Table, Tag, message } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { fileApi } from '../../../shared/files/fileApi'
import { transferApi } from '../api'
import { TransferState } from '../TransferState'
import { TransferShell } from '../TransferShell'
import type { ExportTask, TransferQuery } from '../types'
import { useTransferQuery } from '../useTransferQuery'
import { currentFlowNode } from '../transferStatusDisplay'
import { formatDateTime } from '../formatDateTime'
import { canUseTransferOverviewCacheFallback, readTransferOverviewCache, transferOverviewCacheKey, writeTransferOverviewCache } from '../transferOverviewCache'
import { useAuthStore } from '../../auth/store'
import { taskStatusLabel, transferStatusLabel } from '../transferDisplay'

const types = ['ONBOARDING', 'REGULARIZATION', 'TRANSFER', 'RESIGNATION']
const names: Record<string, string> = { ONBOARDING: '入职', REGULARIZATION: '转正', TRANSFER: '调岗', RESIGNATION: '离职' }

export default function TransferOverviewPage() {
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const [task, setTask] = useState<ExportTask>()
  const user = useAuthStore((state) => state.user)
  const permissionVersion = useAuthStore((state) => state.permissionVersion)
  const queryParams = useMemo<TransferQuery>(() => ({
    type: params.get('type') || undefined,
    status: params.get('status') ? Number(params.get('status')) : undefined,
    page: Number(params.get('page') ?? 1),
    size: 20,
    sortField: 'updateTime',
    sortOrder: 'DESC',
  }), [params])
  const cacheKey = useMemo(() => transferOverviewCacheKey(queryParams, `${user?.userId ?? 'anonymous'}:${permissionVersion}`), [queryParams, user?.userId, permissionVersion])
  const cachedData = useMemo(() => readTransferOverviewCache(cacheKey), [cacheKey])
  const query = useTransferQuery((signal) => transferApi.list(queryParams, signal), [cacheKey], cachedData)
  const cacheFallbackAllowed = canUseTransferOverviewCacheFallback(query.state.status, Boolean(cachedData))
  const displayData = query.state.data ?? (cacheFallbackAllowed ? cachedData : undefined)
  const records = displayData?.records ?? []
  const showingCachedDataAfterFailure = Boolean(cachedData && query.state.data === undefined && cacheFallbackAllowed)
  const displayStatus = showingCachedDataAfterFailure ? (records.length ? 'success' : 'empty') : query.state.status

  useEffect(() => {
    if (query.state.status === 'success' && query.state.data) {
      writeTransferOverviewCache(cacheKey, query.state.data)
    }
  }, [cacheKey, query.state.data, query.state.status])

  const update = (values: Record<string, string | undefined>) => {
    const next = new URLSearchParams(params)
    Object.entries(values).forEach(([key, value]) => value ? next.set(key, value) : next.delete(key))
    if (!('page' in values)) next.set('page', '1')
    setParams(next)
  }

  useEffect(() => {
    if (!task || ['SUCCESS', 'FAILED'].includes(task.status)) return
    const timer = window.setInterval(() => transferApi.exportTask(task.taskId).then(setTask).catch(() => undefined), 2000)
    return () => window.clearInterval(timer)
  }, [task])

  return (
    <TransferShell title="人事流程" description="仅展示后端返回且当前用户有权访问的流程数据。">
      <section className="transfer-workspace flow-records" id="flow-records">
        <div className="transfer-toolbar">
          <Space wrap>
            <Select allowClear value={queryParams.type} placeholder="流程类型" onChange={(value) => update({ type: value })} options={types.map((value) => ({ value, label: names[value] }))} />
            <Select allowClear value={queryParams.status} placeholder="流程状态" onChange={(value) => update({ status: value === undefined ? undefined : String(value) })} options={[0, 1, 2, 3, 4, 5, 6, 7].map((value) => ({ value, label: transferStatusLabel(value) }))} />
            <Button icon={<ReloadOutlined />} onClick={query.retry}>刷新</Button>
          </Space>
          <Button icon={<ExportOutlined />} onClick={async () => {
            try {
              setTask(await transferApi.createExport(queryParams))
              message.success('导出任务已创建')
            } catch (error) {
              message.error(error instanceof Error ? error.message : '创建导出任务失败')
            }
          }}>导出</Button>
        </div>
        {showingCachedDataAfterFailure && <Alert banner type="warning" message="当前显示的是缓存数据" description={query.state.message ?? '最新数据刷新失败，请稍后重试。'} action={<Button size="small" onClick={query.retry}>重试</Button>} />}
        <TransferState status={displayStatus} message={query.state.message} onRetry={query.retry}>
          <Table
            rowKey="processId"
            dataSource={records}
            scroll={{ x: 1050 }}
            pagination={{ current: queryParams.page, pageSize: queryParams.size, total: displayData?.total ?? 0, showSizeChanger: false, onChange: (page) => update({ page: String(page) }) }}
            columns={[
              { title: '流程单号', dataIndex: 'processNo' },
              { title: '类型', dataIndex: 'transferType', render: (value) => names[value] ?? value },
              { title: '关联人员', dataIndex: 'targetEmployeeName', render: (value, row) => value ?? row.employeeNo ?? '--' },
              { title: '当前节点', render: (_, row) => currentFlowNode(row) },
              { title: '状态', dataIndex: 'statusDesc', render: (value) => <Tag>{value}</Tag> },
              { title: '更新时间', dataIndex: 'updateTime', render: formatDateTime },
              { title: '操作', fixed: 'right', render: (_, row) => <Button type="link" onClick={() => navigate(`/hr/flows/${row.processId}`)}>查看详情</Button> },
            ]}
          />
        </TransferState>
        {task && <div className="transfer-task"><span>导出任务：{taskStatusLabel(task.status)}，共 {task.total} 条</span>{task.status === 'SUCCESS' && task.attachmentId && <Button type="link" icon={<DownloadOutlined />} onClick={async () => window.open(await fileApi.downloadUrl(task.attachmentId!), '_blank', 'noopener,noreferrer')}>下载文件</Button>}</div>}
      </section>
    </TransferShell>
  )
}
