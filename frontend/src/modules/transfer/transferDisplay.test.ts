import { describe, expect, it } from 'vitest'
import { formatDisplayDateTime, taskStatusLabel, timelineDescription, timelineStepStatus, transferFieldLabel, transferFieldValue, transferStatusLabel } from './transferDisplay'

describe('transfer display helpers', () => {
  it('renders persisted form fields with Chinese labels and values', () => {
    expect(transferFieldLabel('jobLevel')).toBe('职级')
    expect(transferFieldValue('resignType', 'VOLUNTARY')).toBe('主动离职')
    expect(transferFieldValue('effectiveDate', '2026-07-21T13:40:00')).toBe('2026-07-21')
    expect(transferFieldValue('baseSalary', 12345.6)).toBe('¥12,345.60')
    expect(transferFieldValue('probationRatio', 0.8)).toBe('80%')
    expect(transferStatusLabel(1)).toBe('审批中')
    expect(taskStatusLabel('RUNNING')).toBe('处理中')
    expect(transferFieldLabel('unexpectedField')).toBe('业务字段')
  })

  it('renders completed terminal timeline items as finished', () => {
    expect(timelineDescription({ nodeName: '完成', status: 'APPROVED' })).toBe('完成')
    expect(timelineStepStatus('APPROVED')).toBe('finish')
    expect(timelineStepStatus('REJECTED')).toBe('error')
  })

  it('formats process timestamps consistently', () => {
    expect(formatDisplayDateTime('2026-07-21T13:40:00')).toBe('2026-07-21 13:40')
  })
})
