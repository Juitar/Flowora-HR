import { Alert, Button, Skeleton } from 'antd'
import { ReloadOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import type { ReactNode } from 'react'
import { FloworaEmptyState } from './FloworaEmptyState'
import type { FloworaEmptyVariant } from './FloworaEmptyState'

export type RemoteStatus = 'idle' | 'loading' | 'success' | 'empty' | 'forbidden' | 'unavailable' | 'error'

export interface FloworaStateProps {
  status: RemoteStatus
  message?: string
  onRetry?: () => void
  children: ReactNode
  skeletonRows?: number
  emptyTitle?: string
  emptyDescription?: string
  emptyVariant?: FloworaEmptyVariant
  forbiddenMessage?: string
  unavailableMessage?: string
  errorMessage?: string
}

export function FloworaState({
  status,
  message,
  onRetry,
  children,
  skeletonRows = 5,
  emptyTitle = '暂无数据',
  emptyDescription,
  emptyVariant = 'data',
  forbiddenMessage = '无权访问数据',
  unavailableMessage = '后端服务暂不可用',
  errorMessage = '数据加载失败',
}: FloworaStateProps) {
  if (status === 'idle' || status === 'loading') {
    return (
      <div className="flowora-state-loading" style={{ padding: '24px 0' }} role="status" aria-label="数据加载中">
        <Skeleton active paragraph={{ rows: skeletonRows }} />
      </div>
    )
  }
  if (status === 'empty') {
    return (
      <div className="flowora-state-empty">
        <FloworaEmptyState title={emptyTitle} description={emptyDescription} variant={emptyVariant} />
      </div>
    )
  }
  if (status === 'forbidden') {
    return (
      <Alert
        showIcon
        icon={<SafetyCertificateOutlined />}
        type="warning"
        message={forbiddenMessage}
        description={message}
      />
    )
  }
  if (status === 'unavailable' || status === 'error') {
    return (
      <Alert
        showIcon
        type={status === 'unavailable' ? 'info' : 'error'}
        message={status === 'unavailable' ? unavailableMessage : errorMessage}
        description={message}
        action={onRetry ? <Button size="small" icon={<ReloadOutlined />} onClick={onRetry}>重试</Button> : undefined}
      />
    )
  }
  return <>{children}</>
}
