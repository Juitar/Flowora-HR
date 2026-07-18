import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import { useEffect, useRef } from 'react'
import { Chart } from '@antv/g2'
import type { AttendanceOverview } from '../types/attendance'

const statusLabels: Record<string, string> = { NORMAL: '正常', LATE: '迟到', EARLY_LEAVE: '早退', MIXED: '迟到且早退', ABSENCE: '旷工', LEAVE: '请假', FIELD: '外勤', UNKNOWN: '其他' }
const reducedMotion = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false

export function AttendanceStatusChart({ data }: { data: AttendanceOverview['statusDistribution'] }) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!ref.current || !data.length) return
    ref.current.innerHTML = ''
    const source = data.map((item) => ({ ...item, label: statusLabels[item.status] ?? '其他' }))
    const chart = new Chart({ container: ref.current, autoFit: true, height: 250 })
    chart.coordinate({ type: 'theta', innerRadius: 0.66 })
    chart.interval().data(source).transform({ type: 'stackY' }).encode('y', 'value').encode('color', 'label')
      .scale('color', { range: ['#6979f8', '#f6bd60', '#f28e8e', '#b07aa1', '#ef6f6c', '#59a14f', '#76b7b2', '#bab0ab'] })
      .legend({ color: { position: 'bottom' } }).tooltip({ items: [{ channel: 'y', name: '日报数' }] })
      .animate(reducedMotion() ? false : { enter: { type: 'fadeIn' } })
    chart.render()
    return () => { chart.destroy() }
  }, [data])
  return data.length ? <div ref={ref} className="attendance-overview-chart" aria-label="日报状态分布图" /> : <FloworaEmptyState variant="data" title="本月暂无日报状态" />
}

export function AttendanceAnomalyChart({ data }: { data: AttendanceOverview['anomalyTrend'] }) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!ref.current || !data.length) return
    ref.current.innerHTML = ''
    const chart = new Chart({ container: ref.current, autoFit: true, height: 250 })
    chart.axis('x', { title: '日期' })
    chart.axis('y', { title: '异常日报数' })
    chart.line().data(data).encode('x', 'date').encode('y', 'value').style('stroke', '#6979f8').style('lineWidth', 3)
      .tooltip({ items: [{ channel: 'y', name: '异常日报' }] }).animate(reducedMotion() ? false : { enter: { type: 'fadeIn' } })
    chart.point().data(data).encode('x', 'date').encode('y', 'value').style('fill', '#6979f8').style('r', 4).tooltip(false).animate(false)
    chart.render()
    return () => { chart.destroy() }
  }, [data])
  return data.length ? <div ref={ref} className="attendance-overview-chart" aria-label="近十四天异常趋势图" /> : <FloworaEmptyState variant="data" title="后端未返回异常趋势" />
}
