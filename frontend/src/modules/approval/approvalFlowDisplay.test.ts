import { describe, expect, it } from 'vitest'
import { isActiveApprovalTask, terminalProcessLabel } from './approvalFlowDisplay'

describe('approval flow display', () => {
  it.each([
    ['RUNNING', 'PENDING', true],
    ['RUNNING', 'ESCALATED', true],
    ['CANCELLED', 'CANCELLED', false],
    ['REJECTED', 'REJECTED', false],
    ['APPROVED', 'APPROVED', false],
    ['RUNNING', 'CANCELLED', false],
  ])('treats %s/%s active as %s', (processStatus, taskStatus, expected) => {
    expect(isActiveApprovalTask(processStatus, taskStatus)).toBe(expected)
  })

  it('provides labels only for terminal process states', () => {
    expect(terminalProcessLabel('CANCELLED')).toBe('已撤回')
    expect(terminalProcessLabel('REJECTED')).toBe('已驳回')
    expect(terminalProcessLabel('TERMINATED')).toBe('已终止')
    expect(terminalProcessLabel('RUNNING')).toBeUndefined()
  })
})
