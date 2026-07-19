import { Alert, Button, Skeleton } from 'antd'
import { ReloadOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import type { ReactNode } from 'react'
import type { RemoteStatus } from '../types/report'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'

export function ReportState({ status, message, onRetry, children }: { status: RemoteStatus; message?: string; onRetry?: () => void; children: ReactNode }) {
  if (status === 'loading' || status === 'idle') return <div className="report-state"><Skeleton active paragraph={{ rows: 6 }} /></div>
  if (status === 'empty') return <div className="report-state"><FloworaEmptyState title="暂无数据" description="当前范围内没有记录。" /></div>
  if (status === 'forbidden') return <Alert showIcon icon={<SafetyCertificateOutlined />} type="warning" message="无权访问当前报表" description={message} />
  if (status === 'unavailable' || status === 'error') return <Alert showIcon type={status === 'unavailable' ? 'info' : 'error'} message={status === 'unavailable' ? '报表依赖暂不可用' : '数据加载失败'} description={message} action={onRetry ? <Button size="small" icon={<ReloadOutlined />} onClick={onRetry}>重试</Button> : undefined} />
  return <>{children}</>
}
