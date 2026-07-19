import { describe, expect, it } from 'vitest'
import { currentFlowNode } from './transferStatusDisplay'

describe('current flow node display', () => {
  it('uses terminal labels instead of a stale approval task', () => {
    expect(currentFlowNode({ status: 5, currentNodeName: 'HR 审批' } as never)).toBe('完成')
    expect(currentFlowNode({ status: 3, currentNodeName: 'HR 审批' } as never)).toBe('已驳回')
  })
})
