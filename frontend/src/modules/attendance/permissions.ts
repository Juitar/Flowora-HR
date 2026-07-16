export const attendancePermissions = {
  groupManage: ['att:group:manage'],
  calendarView: ['att:group:manage', 'att:record:view'],
  shiftView: ['att:group:manage', 'att:record:view'],
  recordView: ['att:record:view'],
  monthlyView: ['att:summary:review', 'att:record:view'],
  monthlyReview: ['att:summary:review'],
} as const

export function hasAnyAttendancePermission(granted: readonly string[], required: readonly string[]): boolean {
  return required.length > 0 && required.some((permission) => granted.includes(permission))
}
