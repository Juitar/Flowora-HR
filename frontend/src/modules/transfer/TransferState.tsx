import type { ReactNode } from 'react'
import type { RemoteStatus } from './types'
import { FloworaState } from '../../shared/components/FloworaState'

export function TransferState({ status, message, onRetry, children }: { status: RemoteStatus; message?: string; onRetry?: () => void; children: ReactNode }) {
  return (
    <FloworaState
      status={status}
      message={message}
      onRetry={onRetry}
      skeletonRows={5}
      emptyTitle="暂无符合条件的流程记录"
      emptyVariant="records"
      forbiddenMessage="无权访问人事流程"
      unavailableMessage="后端服务暂不可用"
    >
      {children}
    </FloworaState>
  )
}
