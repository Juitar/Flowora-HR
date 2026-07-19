import { describe, expect, it } from 'vitest'
import { availableReportOptions, isExportRetryable, preferredReportType } from './exportOptions'

describe('report export options', () => {
  it('shows every export type allowed to the account regardless of current view', () => {
    const options = availableReportOptions([
      'report:hr:view',
      'report:attendance:export',
      'report:salary:export',
    ])

    expect(options.map((option) => option.value)).toEqual([
      'HR_OVERVIEW',
      'ATTENDANCE_MONTHLY',
      'COST_ANALYSIS',
      'SALARY_DETAIL',
      'SALARY_BANK_PAYMENT',
    ])
  })

  it('prefers the current page type without hiding the other allowed types', () => {
    const options = availableReportOptions(['report:hr:view', 'report:attendance:export'])

    expect(preferredReportType('attendance', options)).toBe('ATTENDANCE_MONTHLY')
    expect(preferredReportType('salary', options)).toBe('HR_OVERVIEW')
  })

  it('requires a new task when the frozen authorization scope has expired', () => {
    expect(isExportRetryable('EXPORT_AUTHORIZATION_EXPIRED')).toBe(false)
    expect(isExportRetryable('DATA_QUALITY_BLOCKED')).toBe(true)
  })
})
