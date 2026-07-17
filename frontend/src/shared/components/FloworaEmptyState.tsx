import type { ReactNode } from 'react'
import { Typography } from 'antd'
import EmptyNoData from '../../assets/illustrations/empties/empty-no-data.svg?react'

type FloworaEmptyStateProps = {
  title?: string
  description?: string
  className?: string
}

export function FloworaEmptyState({
  title = '暂无数据',
  description,
  className,
}: FloworaEmptyStateProps) {
  return (
    <div className={['flowora-empty-state', className].filter(Boolean).join(' ')}>
      <EmptyNoData aria-hidden="true" />
      <Typography.Text strong>{title}</Typography.Text>
      {description ? <Typography.Text type="secondary">{description}</Typography.Text> : null}
    </div>
  )
}

export function renderFloworaEmpty(componentName?: string): ReactNode {
  const isCollection = componentName === 'Table' || componentName === 'List'
  return (
    <FloworaEmptyState
      title={isCollection ? '暂无记录' : '暂无数据'}
      description={isCollection ? '当前筛选条件下没有记录' : '当前暂无可展示内容'}
    />
  )
}
