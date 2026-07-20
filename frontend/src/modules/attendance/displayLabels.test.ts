import { describe, expect, it } from 'vitest'
import { attendanceAbnormalReasonLabel, attendanceCheckTypeLabel, attendanceRecordStatusLabel, attendanceShiftStatusLabel, attendanceWorkTypeLabel } from './displayLabels'

describe('attendance display labels', () => {
  it('translates persisted attendance codes without exposing raw values', () => {
    expect(attendanceCheckTypeLabel('ON_DUTY')).toBe('上班打卡')
    expect(attendanceRecordStatusLabel('NORMAL')).toBe('正常')
    expect(attendanceRecordStatusLabel('ABNORMAL')).toBe('异常')
    expect(attendanceRecordStatusLabel('REPAIRED')).toBe('已补卡')
    expect(attendanceRecordStatusLabel('CONFIRMED')).toBe('已确认')
    expect(attendanceAbnormalReasonLabel('EARLY_LEAVE')).toBe('早退')
    expect(attendanceWorkTypeLabel('FLEXIBLE')).toBe('弹性工时')
    expect(attendanceShiftStatusLabel('SCHEDULED')).toBe('已排班')
  })

  it('uses a Chinese fallback for unrecognized values', () => {
    expect(attendanceRecordStatusLabel('UNEXPECTED_CODE')).toBe('其他')
  })
})
