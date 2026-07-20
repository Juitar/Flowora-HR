import { describe, expect, it } from 'vitest'
import { timelineDescription, timelineStepStatus, transferFieldLabel, transferFieldValue } from './transferDisplay'

describe('transfer display helpers', () => {
  it('renders persisted form fields with Chinese labels and values', () => {
    expect(transferFieldLabel('jobLevel')).toBe('职级')
    expect(transferFieldValue('resignReason', 'VOLUNTARY')).toBe('主动离职')
    expect(transferFieldLabel('unexpectedField')).toBe('业务字段')
  })

  it('renders completed terminal timeline items as finished', () => {
    expect(timelineDescription({ nodeName: '完成', status: 'APPROVED' })).toBe('完成')
    expect(timelineStepStatus('APPROVED')).toBe('finish')
    expect(timelineStepStatus('REJECTED')).toBe('error')
  })
})
