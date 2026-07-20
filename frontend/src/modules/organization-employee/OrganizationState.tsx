import type { ReactNode } from 'react'
import type { RemoteStatus } from './types'
import { FloworaState } from '../../shared/components/FloworaState'

export function OrganizationState({ status, message, onRetry, children }: { status: RemoteStatus; message?: string; onRetry?: () => void; children: ReactNode }) {
  return (
    <FloworaState
      status={status}
      message={message}
      onRetry={onRetry}
      skeletonRows={5}
      emptyTitle="当前条件下没有可展示的数据"
      forbiddenMessage="无权访问组织与员工数据"
      unavailableMessage="后端服务暂不可用"
    >
      {children}
    </FloworaState>
  )
}
