import { Alert, Tag } from 'antd'
import dayjs from 'dayjs'
import type { QualityResponse } from '../types/report'

export function QualityBanner<T>({ response }: { response: QualityResponse<T> }) {
  const type = response.dataQualityStatus === 'INVALID' ? 'error' : response.dataQualityStatus === 'DEGRADED' ? 'warning' : 'success'
  return <Alert className="report-quality-banner" showIcon type={type} message={<span>数据质量 <Tag color={type}>{response.dataQualityStatus}</Tag></span>} description={<span>{response.qualityMessage || '当前范围已通过报表数据质量检查。'} 数据截至 {dayjs(response.dataAsOf).format('YYYY-MM-DD HH:mm:ss')}{response.fallbackUsed ? '，已使用可信快照降级' : ''}。</span>} />
}
