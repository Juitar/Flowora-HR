import { Alert, Button, Skeleton } from 'antd'
import { ReloadOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import type { ReactNode } from 'react'
import type { RemoteStatus } from '../types/attendance'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'

export function AttendanceState({
  status,
  message,
  onRetry,
  children,
}: {
  status: RemoteStatus
  message?: string
  onRetry?: () => void
  children: ReactNode
}) {
  if (status === 'loading' || status === 'idle') {
    return <div className="attendance-state"><Skeleton active paragraph={{ rows: 5 }} /></div>
  }
  if (status === 'empty') {
    return <div className="attendance-state"><FloworaEmptyState title="暂无数据" description="当前筛选条件下没有记录。" /></div>
  }
  if (status === 'forbidden') {
    return <Alert showIcon icon={<SafetyCertificateOutlined />} type="warning" message="无权访问" description={message ?? '请联系管理员确认考勤数据权限。'} />
  }
  if (status === 'unavailable' || status === 'error') {
    return (
      <Alert
        showIcon
        type={status === 'unavailable' ? 'info' : 'error'}
        message={status === 'unavailable' ? '后端依赖暂不可用' : '数据加载失败'}
        description={message}
        action={onRetry ? <Button size="small" icon={<ReloadOutlined />} onClick={onRetry}>重试</Button> : undefined}
      />
    )
  }
  return <>{children}</>
}
