import { describe, expect, it } from 'vitest'
import { attendancePermissions, hasAnyAttendancePermission } from './permissions'

describe('attendance permission contract', () => {
  it('fails closed when permissions are empty', () => {
    expect(hasAnyAttendancePermission([], attendancePermissions.calendarView)).toBe(false)
    expect(hasAnyAttendancePermission(['att:record:view'], [])).toBe(false)
  })

  it('keeps configuration pages behind manage permission', () => {
    expect(hasAnyAttendancePermission(['att:record:view'], attendancePermissions.calendarView)).toBe(false)
    expect(hasAnyAttendancePermission(['att:group:manage'], attendancePermissions.calendarView)).toBe(true)
    expect(hasAnyAttendancePermission(['att:summary:review'], attendancePermissions.monthlyView)).toBe(true)
    expect(hasAnyAttendancePermission(['report:attendance:view'], attendancePermissions.recordView)).toBe(false)
  })
})
