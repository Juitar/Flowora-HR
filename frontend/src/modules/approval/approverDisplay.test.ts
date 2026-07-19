import { describe, expect, it } from 'vitest'
import { approverFieldLabel, approverNames, approverSummary, approverTimelineSummary } from './approverDisplay'

describe('approval approver display', () => {
  it('formats an assigned approver', () => {
    const approval = {
      mode: 'ASSIGNED' as const,
      approvers: [{ userId: '20', employeeId: '200', displayName: '直属主管' }],
    }

    expect(approverFieldLabel(approval)).toBe('当前审批人')
    expect(approverNames(approval)).toBe('直属主管')
    expect(approverSummary(approval)).toBe('直属主管')
    expect(approverTimelineSummary(approval)).toBe('直属主管 · 处理中')
  })

  it('formats a candidate pool without choosing a primary approver', () => {
    const approval = {
      mode: 'CANDIDATE_POOL' as const,
      approvers: [
        { userId: '20', employeeId: '200', displayName: 'HR甲' },
        { userId: '30', employeeId: '300', displayName: 'HR乙' },
      ],
    }

    expect(approverFieldLabel(approval)).toBe('候选审批人')
    expect(approverNames(approval)).toBe('HR甲、HR乙')
    expect(approverSummary(approval)).toBe('待领取 · HR甲、HR乙')
    expect(approverTimelineSummary(approval)).toBe('候选 2 人 · 处理中')
  })
})
