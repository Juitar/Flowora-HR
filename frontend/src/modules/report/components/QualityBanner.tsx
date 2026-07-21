import { Alert, Tag } from 'antd'
import dayjs from 'dayjs'
import type { QualityResponse } from '../types/report'

export function QualityBanner<T>({ response }: { response: QualityResponse<T> }) {
  const scopeMissing = response.qualityMessage?.includes('授权部门范围')
  const type = scopeMissing ? 'warning' : response.dataQualityStatus === 'INVALID' ? 'error' : response.dataQualityStatus === 'DEGRADED' ? 'warning' : 'success'
  const message = scopeMissing ? '统计范围未就绪' : '数据质量'
  const description = scopeMissing
    ? `当前账号尚未取得可统计的授权部门范围。数据截至 ${dayjs(response.dataAsOf).format('YYYY-MM-DD HH:mm:ss')}，系统未返回跨部门指标。`
    : `${response.qualityMessage || '当前范围已通过报表数据质量检查。'} 数据截至 ${dayjs(response.dataAsOf).format('YYYY-MM-DD HH:mm:ss')}${response.fallbackUsed ? '，已使用可信快照降级' : ''}。`
  return <Alert className="report-quality-banner" showIcon type={type} message={<span>{message} <Tag color={type}>{response.dataQualityStatus}</Tag></span>} description={description} />
}
