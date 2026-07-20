import type { ReactNode } from 'react'
import type { RemoteStatus } from '../types/attendance'
import { FloworaState } from '../../../shared/components/FloworaState'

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
  return (
    <FloworaState
      status={status}
      message={message}
      onRetry={onRetry}
      skeletonRows={5}
      emptyTitle="当前筛选条件下暂无数据"
      forbiddenMessage="无权访问"
      unavailableMessage="后端依赖暂不可用"
    >
      {children}
    </FloworaState>
  )
}
