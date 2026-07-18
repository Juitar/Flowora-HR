import { useEffect, useRef } from 'react'
import { Chart } from '@antv/g2'
import type { TrendValue } from '../types/report'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'

export function TrendChart({ data, color = '#687BFF', seriesName = '指标值', valueFormatter }: { data: TrendValue[]; color?: string; seriesName?: string; valueFormatter?: (value: number) => string }) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!ref.current || !data.length) return
    ref.current.innerHTML = ''
    const chart = new Chart({ container: ref.current, autoFit: true, height: 230 })
    chart.axis('x', { title: '月份' })
    chart.axis('y', { title: seriesName })
    chart.line().data(data).encode('x', 'month').encode('y', 'value').style('stroke', color).style('lineWidth', 3).tooltip({ items: [{ channel: 'y', name: seriesName, valueFormatter }] })
    chart.point().data(data).encode('x', 'month').encode('y', 'value').style('fill', color).style('r', 4).tooltip(false)
    chart.render()
    return () => { chart.destroy() }
  }, [data, color, seriesName, valueFormatter])
  return data.length ? <div ref={ref} className="report-trend-chart" /> : <FloworaEmptyState title="暂无趋势数据" description="后端未返回趋势序列。" />
}
