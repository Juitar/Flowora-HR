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

export function SalaryCostTrendChart({ data }: { data: SalaryOverview['costTrend'] }) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!ref.current || !data.length) return
    ref.current.innerHTML = ''
    const source = data.flatMap((item) => [{ month: item.month, series: '应发', value: item.grossSalary }, { month: item.month, series: '实发', value: item.netSalary }])
    const chart = new Chart({ container: ref.current, autoFit: true, height: 250 })
    chart.axis('x', { title: '月份' })
    chart.axis('y', { title: '金额（元）' })
    chart.line().data(source).encode('x', 'month').encode('y', 'value').encode('color', 'series').style('lineWidth', 3)
      .scale('color', { range: ['#7568df', '#65d6be'] }).tooltip({ items: [{ channel: 'y', name: '金额' }] })
      .animate(reducedMotion() ? false : { enter: { type: 'fadeIn' } })
    chart.point().data(source).encode('x', 'month').encode('y', 'value').encode('color', 'series').style('r', 3).tooltip(false).animate(false)
    chart.render()
    return () => { chart.destroy() }
  }, [data])
  return data.length ? <div ref={ref} className="salary-overview-chart" aria-label="近六个月薪资成本趋势图" /> : <FloworaEmptyState title="暂无历史成本数据" variant="records" />
}

export function SalaryItemCompositionChart({ data }: { data: SalaryOverview['itemComposition'] }) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!ref.current || !data.length) return
    ref.current.innerHTML = ''
    const chart = new Chart({ container: ref.current, autoFit: true, height: 250 })
    chart.coordinate({ type: 'theta', innerRadius: 0.62 })
    chart.interval().data(data).transform({ type: 'stackY' }).encode('y', 'amount').encode('color', 'itemName')
      .scale('color', { range: ['#7568df', '#65b9ff', '#65d6be', '#f6bd60', '#f28e8e', '#b07aa1', '#76b7b2', '#bab0ab'] })
      .legend({ color: { position: 'bottom' } }).tooltip({ items: [{ channel: 'y', name: '金额' }] })
      .animate(reducedMotion() ? false : { enter: { type: 'fadeIn' } })
    chart.render()
    return () => { chart.destroy() }
  }, [data])
  return data.length ? <div ref={ref} className="salary-overview-chart" aria-label="薪资项目构成图" /> : <FloworaEmptyState title="本月暂无薪资项目明细" variant="records" />
}

export function SalaryChangeDistributionChart({ data }: { data: SalaryOverview['salaryChangeDistribution'] }) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!ref.current || !data.some((item) => item.count > 0)) return
    ref.current.innerHTML = ''
    const chart = new Chart({ container: ref.current, autoFit: true, height: 250 })
    chart.axis('x', { title: '与上月实发对比' })
    chart.axis('y', { title: '员工数' })
    chart.interval().data(data).encode('x', 'range').encode('y', 'count').encode('color', 'range')
      .scale('color', { range: ['#ef6f6c', '#f6bd60', '#9c8ce8', '#65b9ff', '#65d6be'] })
      .legend(false).tooltip({ items: [{ channel: 'y', name: '员工数' }] })
      .animate(reducedMotion() ? false : { enter: { type: 'fadeIn' } })
    chart.render()
    return () => { chart.destroy() }
  }, [data])
  return data.some((item) => item.count > 0) ? <div ref={ref} className="salary-overview-chart" aria-label="薪资变动分布图" /> : <FloworaEmptyState title="缺少上月可比工资条" description="工资变动分布将在连续两个月完成核算后展示。" variant="data" />
}
