import { describe, expect, it } from 'vitest'
import { approvalTrendTooltipItem, approvalTrendTooltipTitle } from './ApprovalStatisticsPanel'

describe('approval trend tooltip', () => {
  it('uses user-facing labels instead of internal chart field names', () => {
    const datum = { date: '07-18', value: 6, series: '提交申请' }

    expect(approvalTrendTooltipTitle(datum)).toBe('日期：07-18')
    expect(approvalTrendTooltipItem(datum)).toEqual({ name: '提交申请', value: '6 次' })
  })
})
