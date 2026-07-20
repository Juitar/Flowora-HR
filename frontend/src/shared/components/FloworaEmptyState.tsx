import type { ReactNode } from 'react'
import { Typography } from 'antd'
import emptyNoConfig from '../../assets/illustrations/empties/empty-no-config.svg?url'
import emptyNoData from '../../assets/illustrations/empties/empty-no-data.svg?url'
import emptyNoRecords from '../../assets/illustrations/empties/empty-no-records.svg?url'

export type FloworaEmptyVariant = 'config' | 'data' | 'records'

type FloworaEmptyStateProps = {
  title?: string
  description?: string
  className?: string
  variant?: FloworaEmptyVariant
}

const illustrations: Record<FloworaEmptyVariant, string> = {
  config: emptyNoConfig,
  data: emptyNoData,
  records: emptyNoRecords,
}

export function FloworaEmptyState({
  title = '暂无数据',
  description,
  className,
  variant = 'data',
}: FloworaEmptyStateProps) {
  return (
    <div className={['flowora-empty-state', className].filter(Boolean).join(' ')}>
      <img src={illustrations[variant]} alt="" aria-hidden="true" />
      <Typography.Text strong>{title}</Typography.Text>
      {description ? <Typography.Text type="secondary">{description}</Typography.Text> : null}
    </div>
  )
}

export function renderFloworaEmpty(componentName?: string): ReactNode {
  const isCollection = componentName === 'Table' || componentName === 'List'
  return (
    <FloworaEmptyState
      variant={isCollection ? 'records' : 'data'}
      title={isCollection ? '暂无记录' : '暂无数据'}
      description={isCollection ? '当前筛选条件下没有记录' : '当前暂无可展示内容'}
    />
  )
}
