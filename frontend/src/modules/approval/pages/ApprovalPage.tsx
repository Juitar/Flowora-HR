import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import {
  AuditOutlined,
  CheckCircleOutlined,
  ClockCircleOutlined,
  CloseCircleOutlined,
  ExclamationCircleOutlined,
  FileSearchOutlined,
  NotificationOutlined,
  ReloadOutlined,
  SearchOutlined,
} from '@ant-design/icons'
import {
  Alert,
  Breadcrumb,
  Button,
  Card,
  DatePicker,
  Input,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { Dayjs } from 'dayjs'
import dayjs from 'dayjs'
import { useCallback, useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { ApiError } from '../../../shared/http/client'
import { useAuthStore } from '../../auth/store'
import { approvalApi } from '../api'
import { ApprovalActionModal, type ApprovalAction } from '../components/ApprovalActionModal'
import { ApprovalDetailDrawer } from '../components/ApprovalDetailDrawer'
import { ApprovalStatisticsPanel } from '../components/ApprovalStatisticsPanel'
import type {
  ProcessDefinition,
  ProcessDetail,
  ProcessInstance,
  ProcessStatisticsSummary,
  ProcessStatisticsTrend,
  ProcessTask,
} from '../types'
import '../approval.css'

type TabKey = 'pending' | 'mine' | 'completed'
type Row = ProcessTask | ProcessInstance
type DateRange = [Dayjs | null, Dayjs | null] | null
const PAGE_SIZE = 20

function ApprovalListSkeleton() {
  return <div className="approval-list-skeleton" role="status" aria-label="审批列表加载中">
    <span className="approval-skeleton-line approval-skeleton-line--heading" />
    <span className="approval-skeleton-line" />
    <span className="approval-skeleton-line" />
    <span className="approval-skeleton-line" />
    <span className="approval-skeleton-line" />
    <span className="approval-skeleton-line approval-skeleton-line--ending" />
  </div>
}

const statusLabel: Record<string, string> = {
  RUNNING: '审批中', PENDING: '待处理', APPROVED: '已通过', REJECTED: '已驳回',
  CANCELLED: '已撤回', TERMINATED: '已终止', ESCALATED: '已升级',
}

function formatTime(value?: string) {
  return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '-'
}

function isTask(row: Row): row is ProcessTask {
  return 'taskId' in row
}

function statusCount(summary: ProcessStatisticsSummary | null, status: string) {
  return summary?.submittedInstanceStatusCounts.find((item) => item.status === status)?.count ?? 0
}

function dateRangeFromQuery(dateFrom?: string, dateTo?: string): DateRange {
  const from = dateFrom && dayjs(dateFrom, 'YYYY-MM-DD', true).isValid() ? dayjs(dateFrom) : null
  const to = dateTo && dayjs(dateTo, 'YYYY-MM-DD', true).isValid() ? dayjs(dateTo) : null
  return from || to ? [from, to] : null
}

export default function ApprovalPage() {
  const navigate = useNavigate()
  const permissions = useAuthStore((state) => state.permissions)
  const canListTasks = permissions.includes('process:task:list')
  const canViewInstances = permissions.includes('process:instance:view')
  const canUseTaskViews = canListTasks && canViewInstances
  const canManageOutbox = permissions.includes('process:outbox:manage')
  const [params, setParams] = useSearchParams()

  const requestedTab = params.get('tab') as TabKey | null
  const tab: TabKey = requestedTab === 'mine' || (canUseTaskViews && (requestedTab === 'pending' || requestedTab === 'completed'))
    ? (requestedTab ?? 'mine') as TabKey
    : canUseTaskViews ? 'pending' : 'mine'
  const page = Math.max(1, Number(params.get('page')) || 1)
  const processType = params.get('processType') || undefined
  const status = params.get('status') || undefined
  const keyword = params.get('keyword') || undefined
  const dateFrom = params.get('dateFrom') || undefined
  const dateTo = params.get('dateTo') || undefined
  const requestedStatisticsDays = Number(params.get('days'))
  const statisticsDays = [7, 30, 90].includes(requestedStatisticsDays) ? requestedStatisticsDays : 30
  const requestedInstanceId = params.get('instanceId')

  const [draftType, setDraftType] = useState(processType)
  const [draftStatus, setDraftStatus] = useState(status)
  const [draftKeyword, setDraftKeyword] = useState(keyword ?? '')
  const [draftDateRange, setDraftDateRange] = useState<DateRange>(
    () => dateRangeFromQuery(dateFrom, dateTo),
  )
  const [rows, setRows] = useState<Row[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [detail, setDetail] = useState<ProcessDetail | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [action, setAction] = useState<ApprovalAction | null>(null)
  const [actionLoading, setActionLoading] = useState(false)
  const [definitions, setDefinitions] = useState<ProcessDefinition[]>([])
  const [statisticsSummary, setStatisticsSummary] = useState<ProcessStatisticsSummary | null>(null)
  const [statisticsTrend, setStatisticsTrend] = useState<ProcessStatisticsTrend | null>(null)
  const [statisticsLoading, setStatisticsLoading] = useState(false)
  const [statisticsError, setStatisticsError] = useState('')

  useEffect(() => {
    if (!canListTasks) {
      setDefinitions([])
      return
    }
    approvalApi.definitions().then(setDefinitions).catch(() => setDefinitions([]))
  }, [canListTasks])

  useEffect(() => {
    setDraftType(processType)
    setDraftStatus(status)
    setDraftKeyword(keyword ?? '')
    setDraftDateRange(dateRangeFromQuery(dateFrom, dateTo))
  }, [dateFrom, dateTo, keyword, processType, status, tab])

  const typeName = useCallback((value: string) => definitions.find((item) => item.processType === value)?.displayName || value, [definitions])

  const loadList = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      if ((tab === 'mine' && !canViewInstances) || (tab !== 'mine' && !canListTasks)) {
        setRows([])
        setTotal(0)
        setError('当前账号没有该审批列表的查看权限')
        return
      }
      const filters = { processType, status: tab === 'pending' ? undefined : status, keyword, dateFrom, dateTo }
      const result = tab === 'pending' ? await approvalApi.pending(page, PAGE_SIZE, filters)
        : tab === 'completed' ? await approvalApi.completed(page, PAGE_SIZE, filters)
          : await approvalApi.mine(page, PAGE_SIZE, filters)
      setRows(result.records)
      setTotal(result.total)
    } catch (cause) {
      setRows([])
      setTotal(0)
      setError(cause instanceof Error ? cause.message : '审批列表加载失败')
    } finally {
      setLoading(false)
    }
  }, [canListTasks, canViewInstances, dateFrom, dateTo, keyword, page, processType, status, tab])

  const loadStatistics = useCallback(async () => {
    if (!canListTasks) {
      setStatisticsSummary(null)
      setStatisticsTrend(null)
      setStatisticsError('当前账号没有审批统计查看权限')
      return
    }
    setStatisticsLoading(true)
    setStatisticsError('')
    try {
      const [summaryResult, trendResult] = await Promise.all([
        approvalApi.statisticsSummary(statisticsDays),
        approvalApi.statisticsTrend(statisticsDays),
      ])
      setStatisticsSummary(summaryResult)
      setStatisticsTrend(trendResult)
    } catch (cause) {
      setStatisticsSummary(null)
      setStatisticsTrend(null)
      setStatisticsError(cause instanceof Error ? cause.message : '审批统计加载失败')
    } finally {
      setStatisticsLoading(false)
    }
  }, [canListTasks, statisticsDays])

  const updateQuery = (changes: Record<string, string | undefined>) => {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([key, value]) => value ? next.set(key, value) : next.delete(key))
    setParams(next)
  }

  useEffect(() => { void loadList() }, [loadList])
  useEffect(() => { void loadStatistics() }, [loadStatistics])

  const openDetail = useCallback(async (instanceId: string, nextAction?: ApprovalAction) => {
    setDetailLoading(true)
    try {
      const result = await approvalApi.detail(instanceId)
      setDetail(result)
      if (nextAction) setAction(nextAction)
    } catch (cause) {
      message.error(cause instanceof Error ? cause.message : '审批详情加载失败')
    } finally {
      setDetailLoading(false)
    }
  }, [])

  const closeDetail = () => {
    setDetail(null)
    setAction(null)
    if (!params.has('instanceId')) return
    const next = new URLSearchParams(params)
    next.delete('instanceId')
    setParams(next, { replace: true })
  }

  useEffect(() => {
    if (!requestedInstanceId) return
    if (!/^\d{1,20}$/.test(requestedInstanceId) || requestedInstanceId === '0') {
      message.error('审批详情链接无效')
      closeDetail()
      return
    }
    void openDetail(requestedInstanceId)
  }, [openDetail, requestedInstanceId])

  const runAction = async (comment: string) => {
    if (!detail || !action) return
    setActionLoading(true)
    try {
      const updated = action === 'CANCEL'
        ? await approvalApi.cancel(detail.instanceId, detail.version, comment)
        : action === 'URGE'
          ? await approvalApi.urge(detail.currentTask!.taskId, comment)
          : action === 'APPROVE'
            ? await approvalApi.approve(detail.currentTask!.taskId, detail.currentTask!.version, comment)
            : await approvalApi.reject(detail.currentTask!.taskId, detail.currentTask!.version, comment)
      setDetail(updated)
      setAction(null)
      message.success(action === 'URGE' ? '催办已记录，通知等待投递' : '操作成功')
      await Promise.all([loadList(), loadStatistics()])
    } catch (cause) {
      if (cause instanceof ApiError && (cause.status === 409 || cause.status === 429)) {
        message.warning(cause.status === 429 ? cause.message : '审批状态已变化，已刷新详情')
        setDetail(await approvalApi.detail(detail.instanceId))
        await loadList()
        setAction(null)
      } else {
        message.error(cause instanceof Error ? cause.message : '操作失败')
        throw cause
      }
    } finally {
      setActionLoading(false)
    }
  }

  const applyFilters = () => updateQuery({
    processType: draftType,
    status: tab === 'pending' ? undefined : draftStatus,
    keyword: draftKeyword.trim() || undefined,
    dateFrom: draftDateRange?.[0]?.format('YYYY-MM-DD'),
    dateTo: draftDateRange?.[1]?.format('YYYY-MM-DD'),
    page: '1',
  })

  const resetFilters = () => {
    setDraftType(undefined)
    setDraftStatus(undefined)
    setDraftKeyword('')
    setDraftDateRange(null)
    updateQuery({ processType: undefined, status: undefined, keyword: undefined,
      dateFrom: undefined, dateTo: undefined, page: '1' })
  }

  const todayAdded = rows.filter((row) => new Date(row.submittedAt).toDateString() === new Date().toDateString()).length
  const overdue = rows.filter((row) => isTask(row) && row.dueTime && new Date(row.dueTime).getTime() < Date.now()).length
  const escalated = rows.filter((row) => row.status === 'ESCALATED').length
  const metrics = tab === 'mine' ? [
    { label: '审批中', value: statusCount(statisticsSummary, 'RUNNING'), tone: 'blue', icon: <ClockCircleOutlined /> },
    { label: '已通过', value: statusCount(statisticsSummary, 'APPROVED'), tone: 'green', icon: <CheckCircleOutlined /> },
    { label: '已驳回', value: statusCount(statisticsSummary, 'REJECTED'), tone: 'red', icon: <CloseCircleOutlined /> },
    { label: '可撤回', value: rows.filter((row) => row.allowedActions.includes('CANCEL')).length, tone: 'orange', icon: <ReloadOutlined /> },
  ] : tab === 'pending' ? [
    { label: '待审批', value: statisticsSummary?.pendingTaskCount ?? 0, tone: 'blue', icon: <AuditOutlined /> },
    { label: '今日新增', value: todayAdded, tone: 'green', icon: <ClockCircleOutlined /> },
    { label: '已超时', value: overdue, tone: 'orange', icon: <ExclamationCircleOutlined /> },
    { label: '风险事项', value: escalated, tone: 'red', icon: <NotificationOutlined /> },
  ] : [
    { label: '已处理', value: statisticsSummary?.handledTaskCount ?? 0, tone: 'blue', icon: <FileSearchOutlined /> },
    { label: '已通过', value: statisticsSummary?.handledTaskStatusCounts.find((item) => item.status === 'APPROVED')?.count ?? 0, tone: 'green', icon: <CheckCircleOutlined /> },
    { label: '已驳回', value: statisticsSummary?.handledTaskStatusCounts.find((item) => item.status === 'REJECTED')?.count ?? 0, tone: 'red', icon: <CloseCircleOutlined /> },
    { label: `近 ${statisticsDays} 天`, value: statisticsSummary?.handledTaskCount ?? 0, tone: 'violet', icon: <ClockCircleOutlined /> },
  ]

  const columns: ColumnsType<Row> = [
    {
      title: tab === 'mine' ? '流程标题' : '审批标题', dataIndex: 'title', width: 250,
      render: (value: string, row) => <button className="approval-title-link" onClick={() => void openDetail(row.instanceId)}><span>{value}</span><small>流程 ID · {row.instanceId}</small></button>,
    },
    { title: tab === 'mine' ? '申请类型' : '业务类型', dataIndex: 'processType', width: 132, render: (value: string) => typeName(value) },
    ...(tab === 'mine' ? [
      { title: '业务编号', dataIndex: 'businessKey', width: 150, render: (value: string) => value || '-' },
      { title: '当前节点', width: 130, render: (_: unknown, row: Row) => row.status === 'RUNNING' ? '审批处理中' : '流程已结束' },
    ] : [
      { title: '申请人', dataIndex: 'applicantSummary', width: 120 },
      { title: '当前节点', dataIndex: 'nodeName', width: 140 },
    ]),
    { title: '提交时间', dataIndex: 'submittedAt', width: 175, render: formatTime },
    {
      title: tab === 'mine' ? '流程状态' : '状态', dataIndex: 'status', width: 106,
      render: (value: string) => <Tag className={`approval-status approval-status--${value.toLowerCase()}`}>{statusLabel[value] || value}</Tag>,
    },
    {
      title: '操作', key: 'action', fixed: 'right', width: tab === 'pending' ? 184 : 142,
      render: (_: unknown, row: Row) => <Space size={4}>
        <Button type="link" size="small" onClick={() => void openDetail(row.instanceId)}>查看详情</Button>
        {tab === 'mine' && row.allowedActions.includes('CANCEL') && <Button type="link" size="small" onClick={() => void openDetail(row.instanceId, 'CANCEL')}>撤回</Button>}
        {tab === 'pending' && row.allowedActions.includes('APPROVE') && <Button className="table-pass-action" type="link" size="small" onClick={() => void openDetail(row.instanceId, 'APPROVE')}>通过</Button>}
        {tab === 'pending' && row.allowedActions.includes('REJECT') && <Button danger type="link" size="small" onClick={() => void openDetail(row.instanceId, 'REJECT')}>驳回</Button>}
      </Space>,
    },
  ]

  const tabItems = [
    ...(canUseTaskViews ? [{ key: 'pending', label: '我的待办' }, { key: 'completed', label: '已处理' }] : []),
    { key: 'mine', label: '我的申请' },
  ]

  return <div className="approval-page">
    <div className="approval-page-heading">
      <div>
        <Breadcrumb items={[{ title: '首页' }, { title: '审批中心' }, { title: tab === 'pending' ? '我的待办' : tab === 'mine' ? '我的申请' : '已处理' }]} />
        <Typography.Title level={2}>审批中心</Typography.Title>
        <Typography.Paragraph>集中查看申请进度，安全处理每一项人事审批。</Typography.Paragraph>
      </div>
      {canManageOutbox && <Button onClick={() => navigate('/approvals/outbox')}>投递运维</Button>}
    </div>

    <section className="approval-hero-card">
      <div className="approval-hero-copy">
        <span className="approval-kicker">FLOWORA APPROVAL</span>
        <Typography.Title level={3}>{tab === 'pending' ? '我的待办' : tab === 'mine' ? '我的申请' : '已处理'}</Typography.Title>
        <Typography.Paragraph>{tab === 'pending' ? '处理需要审批的人事流程' : tab === 'mine' ? '查看和管理提交的所有审批申请' : '回顾已经完成处理的审批任务'}</Typography.Paragraph>
      </div>
      <Tabs className="approval-view-tabs" activeKey={tab} items={tabItems}
        onChange={(key) => updateQuery({ tab: key, page: '1', status: undefined })} />
    </section>

    <section className="approval-metric-grid" aria-label="审批统计">
      {metrics.map((metric) => <article className={`approval-metric-card approval-metric-card--${metric.tone}`} key={metric.label}>
        <div><span>{metric.label}</span><strong>{statisticsLoading ? '—' : metric.value}</strong></div>
        <i>{metric.icon}</i>
      </article>)}
    </section>

    <Card className="approval-filter-card" bordered={false}>
      <div className="approval-filter-heading"><div><SearchOutlined /><span>筛选审批</span></div><small>日期范围按提交时间筛选全部结果</small></div>
      <div className="approval-filter-grid">
        <label><span>申请类型</span><Select allowClear placeholder="全部类型" value={draftType}
          options={definitions.map((item) => ({ value: item.processType, label: item.displayName }))}
          onChange={setDraftType} /></label>
        <label><span>流程状态</span><Select allowClear disabled={tab === 'pending'} placeholder={tab === 'pending' ? '待处理' : '全部状态'} value={draftStatus}
          options={(tab === 'mine' ? ['RUNNING', 'APPROVED', 'REJECTED', 'CANCELLED'] : ['APPROVED', 'REJECTED', 'CANCELLED'])
            .map((value) => ({ value, label: statusLabel[value] }))} onChange={setDraftStatus} /></label>
        <label><span>发起时间</span><DatePicker.RangePicker value={draftDateRange}
          onChange={(value) => setDraftDateRange(value as DateRange)} /></label>
        <label className="approval-keyword-filter"><span>关键词搜索</span><Input allowClear prefix={<SearchOutlined />} value={draftKeyword}
          placeholder="成员、审批单号、流程名称、业务数据" onChange={(event) => setDraftKeyword(event.target.value)} onPressEnter={applyFilters} /></label>
        <div className="approval-filter-actions"><Button onClick={resetFilters}>重置</Button><Button type="primary" icon={<SearchOutlined />} onClick={applyFilters}>查询</Button></div>
      </div>
    </Card>

    <Card className="approval-list-card" bordered={false} aria-busy={loading}>
      <div className="approval-list-header"><div><Typography.Title level={4}>{tab === 'pending' ? '审批任务列表' : tab === 'mine' ? '审批申请列表' : '已处理任务'}</Typography.Title><span>共 {total} 条记录</span></div><Button icon={<ReloadOutlined />} disabled={loading} onClick={() => void loadList()}>刷新</Button></div>
      {error && <Alert type="error" showIcon message={error} action={<Button onClick={() => void loadList()}>重试</Button>} />}
      {loading ? <ApprovalListSkeleton /> : <Table<Row> className="approval-table" rowKey={(row) => isTask(row) ? row.taskId : row.instanceId}
        columns={columns} dataSource={rows} scroll={{ x: 1080 }}
        locale={{ emptyText: <FloworaEmptyState variant="records" title="暂无审批记录" /> }}
        pagination={{ current: page, pageSize: PAGE_SIZE, total, showSizeChanger: false, showTotal: (count) => `共 ${count} 条`, onChange: (next) => updateQuery({ page: String(next) }) }} />}
    </Card>

    <details className="approval-insights">
      <summary>查看近 {statisticsDays} 天审批趋势与分类</summary>
      <ApprovalStatisticsPanel days={statisticsDays} summary={statisticsSummary} trend={statisticsTrend}
        loading={statisticsLoading} error={statisticsError} typeName={typeName}
        onDaysChange={(days) => updateQuery({ days: String(days) })} onRetry={() => void loadStatistics()} />
    </details>

    <ApprovalDetailDrawer detail={detail} loading={detailLoading} actionLoading={actionLoading}
      definitions={definitions} onClose={closeDetail} onAction={setAction} />
    <ApprovalActionModal action={action} detail={detail} loading={actionLoading}
      onCancel={() => setAction(null)} onConfirm={runAction} />
  </div>
}
