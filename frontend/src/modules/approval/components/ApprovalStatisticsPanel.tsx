import { useEffect, useRef } from 'react'
import { Chart } from '@antv/g2'
import { Alert, Card, Col, Divider, Row, Select, Skeleton, Space, Statistic, Tag, Typography } from 'antd'
import type { ProcessStatisticsSummary, ProcessStatisticsTrend } from '../types'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'

interface ApprovalStatisticsPanelProps {
  days: number
  summary: ProcessStatisticsSummary | null
  trend: ProcessStatisticsTrend | null
  loading: boolean
  error: string
  typeName: (processType: string) => string
  onDaysChange: (days: number) => void
  onRetry: () => void
}

const statusLabel: Record<string, string> = {
  RUNNING: '审批中', APPROVED: '已通过', REJECTED: '已驳回',
  CANCELLED: '已撤回', TERMINATED: '已终止',
}

const statusColor: Record<string, string> = {
  RUNNING: 'processing', APPROVED: 'success', REJECTED: 'error',
  CANCELLED: 'default', TERMINATED: 'default',
}

type ApprovalTrendDatum = { date: string; value: number; series: string }

export function approvalTrendTooltipTitle(datum: ApprovalTrendDatum) {
  return `日期：${datum.date}`
}

export function approvalTrendTooltipItem(datum: ApprovalTrendDatum) {
  return { name: datum.series, value: `${datum.value} 次` }
}

function ApprovalTrendChart({ trend }: { trend: ProcessStatisticsTrend }) {
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!containerRef.current || trend.points.length === 0) return
    containerRef.current.innerHTML = ''
    const data = trend.points.flatMap((point) => [
      { date: point.date.slice(5), value: point.submittedInstances, series: '提交申请' },
      { date: point.date.slice(5), value: point.handledTasks, series: '处理任务' },
    ])
    const chart = new Chart({ container: containerRef.current, autoFit: true, height: 220 })
    chart
      .line()
      .data(data)
      .encode('x', 'date')
      .encode('y', 'value')
      .encode('color', 'series')
      .scale('color', { range: ['#687BFF', '#65D6BE'] })
      .style('lineWidth', 2.5)
      .tooltip({ title: approvalTrendTooltipTitle, items: [approvalTrendTooltipItem] })
      .animate('enter', { type: 'fadeIn' })
    chart
      .point()
      .data(data)
      .encode('x', 'date')
      .encode('y', 'value')
      .encode('color', 'series')
      .scale('color', { range: ['#687BFF', '#65D6BE'] })
      .style('r', 2.5)
      .tooltip(false)
    chart.render()
    return () => chart.destroy()
  }, [trend])

  return <div ref={containerRef} style={{ width: '100%', minHeight: 220 }} aria-label="本人审批活动趋势图" />
}

function CategoryTags({ title, items, typeName }: {
  title: string
  items: ProcessStatisticsSummary['pendingByProcessType']
  typeName: (processType: string) => string
}) {
  return <div>
    <Typography.Text type="secondary">{title}</Typography.Text>
    <div style={{ marginTop: 8 }}>
      {items.length > 0
        ? <Space wrap>{items.map((item) => <Tag key={item.processType}>{typeName(item.processType)} {item.count}</Tag>)}</Space>
        : <Typography.Text type="secondary">暂无</Typography.Text>}
    </div>
  </div>
}

export function ApprovalStatisticsPanel({ days, summary, trend, loading, error, typeName,
  onDaysChange, onRetry }: ApprovalStatisticsPanelProps) {
  return <Card title="我的审批概览" extra={<Select value={days} onChange={onDaysChange} style={{ width: 120 }}
    options={[7, 30, 90].map((value) => ({ value, label: `近 ${value} 天` }))} />}>
    {error && <Alert type="error" showIcon message="审批统计暂不可用" description={error}
      action={<Typography.Link onClick={onRetry}>重试</Typography.Link>} style={{ marginBottom: 16 }} />}
    {loading && !summary ? <Skeleton active paragraph={{ rows: 5 }} /> : summary && <>
      <Row gutter={[16, 16]}>
        <Col xs={12} lg={6}><Statistic title="当前待办" value={summary.pendingTaskCount} /></Col>
        <Col xs={12} lg={6}><Statistic title={`近 ${days} 天已处理`} value={summary.handledTaskCount} /></Col>
        <Col xs={12} lg={6}><Statistic title={`近 ${days} 天已提交`} value={summary.submittedInstanceCount} /></Col>
        <Col xs={12} lg={6}><Statistic title={`近 ${days} 天已办结`} value={summary.completedInstanceCount} /></Col>
      </Row>
      <Divider />
      <Row gutter={[24, 24]}>
        <Col xs={24} lg={16}>
          <Typography.Title level={5}>活动趋势</Typography.Title>
          {trend && trend.points.length > 0 ? <ApprovalTrendChart trend={trend} />
            : <FloworaEmptyState title="暂无趋势数据" />}
        </Col>
        <Col xs={24} lg={8}>
          <Space direction="vertical" size="large" style={{ width: '100%' }}>
            <div>
              <Typography.Text type="secondary">本人申请状态</Typography.Text>
              <div style={{ marginTop: 8 }}><Space wrap>{summary.submittedInstanceStatusCounts
                .filter((item) => item.count > 0)
                .map((item) => <Tag key={item.status} color={statusColor[item.status]}>
                  {statusLabel[item.status] || item.status} {item.count}
                </Tag>)}</Space></div>
            </div>
            <div>
              <Typography.Text type="secondary">本人处理结果</Typography.Text>
              <div style={{ marginTop: 8 }}><Space wrap>{summary.handledTaskStatusCounts
                .filter((item) => item.count > 0)
                .map((item) => <Tag key={item.status} color={statusColor[item.status]}>
                  {statusLabel[item.status] || item.status} {item.count}
                </Tag>)}</Space></div>
            </div>
            <CategoryTags title="当前待办分类" items={summary.pendingByProcessType} typeName={typeName} />
            <CategoryTags title={`近 ${days} 天申请分类`} items={summary.submittedByProcessType} typeName={typeName} />
          </Space>
        </Col>
      </Row>
    </>}
  </Card>
}
