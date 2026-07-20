import type { ReactNode } from 'react'
import type { RemoteStatus } from '../types/report'
import { FloworaState } from '../../../shared/components/FloworaState'

export function ReportState({ status, message, onRetry, children }: { status: RemoteStatus; message?: string; onRetry?: () => void; children: ReactNode }) {
  return (
    <FloworaState
      status={status}
      message={message}
      onRetry={onRetry}
      skeletonRows={6}
      emptyTitle="暂无数据"
      emptyDescription="当前范围内没有记录。"
      forbiddenMessage="无权访问当前报表"
      unavailableMessage="报表依赖暂不可用"
    >
      {children}
    </FloworaState>
  )
}
