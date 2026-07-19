import { Chart } from '@antv/g2'
import { useEffect, useRef } from 'react'
import type { SalaryOverview } from '../types/salary'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'

const statusLabels: Record<string, string> = {
  DRAFT: '草稿', CALCULATING: '计算中', RETRYING: '自动重试', CALCULATED: '已计算', APPROVING: '审批中',
  APPROVED: '已审批', REJECTED: '已驳回', PUBLISHED: '已发布', PAID: '已实发',
  LOCKED: '已归档', FAILED: '计算失败', BLOCKED: '已阻断',
}
const reducedMotion = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false

export function SalaryStatusChart({ data }: { data: SalaryOverview['statusDistribution'] }) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!ref.current || !data.length) return
    ref.current.innerHTML = ''
    const source = data.map((item) => ({ label: statusLabels[item.status] ?? '其他', value: item.count }))
    const chart = new Chart({ container: ref.current, autoFit: true, height: 250 })
    chart.coordinate({ type: 'theta', innerRadius: 0.66 })
    chart.interval().data(source).transform({ type: 'stackY' }).encode('y', 'value').encode('color', 'label')
      .scale('color', { range: ['#7568df', '#65b9ff', '#65d6be', '#f6bd60', '#f28e8e', '#9c8ce8'] })
      .legend({ color: { position: 'bottom' } }).tooltip({ items: [{ channel: 'y', name: '批次数' }] })
      .animate(reducedMotion() ? false : { enter: { type: 'fadeIn' } })
    chart.render()
    return () => { chart.destroy() }
  }, [data])
  return data.length ? <div ref={ref} className="salary-overview-chart" aria-label="薪资批次状态分布图" /> : <FloworaEmptyState title="本月暂无薪资批次" variant="data" />
}

export function SalaryNetTrendChart({ data }: { data: SalaryOverview['netSalaryTrend'] }) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!ref.current || !data.length) return
    ref.current.innerHTML = ''
    const chart = new Chart({ container: ref.current, autoFit: true, height: 250 })
    chart.axis('x', { title: '月份' })
    chart.axis('y', { title: '实发金额（元）' })
    chart.line().data(data).encode('x', 'month').encode('y', 'value').style('stroke', '#7568df').style('lineWidth', 3)
      .tooltip({ items: [{ channel: 'y', name: '实发合计' }] }).animate(reducedMotion() ? false : { enter: { type: 'fadeIn' } })
    chart.point().data(data).encode('x', 'month').encode('y', 'value').style('fill', '#7568df').style('r', 4).tooltip(false).animate(false)
    chart.render()
    return () => { chart.destroy() }
  }, [data])
  return data.length ? <div ref={ref} className="salary-overview-chart" aria-label="近六个月实发金额趋势图" /> : <FloworaEmptyState title="暂无历史薪资结果" variant="records" />
}
