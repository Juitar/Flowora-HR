const checkTypeLabels: Record<string, string> = { ON_DUTY: '上班打卡', OFF_DUTY: '下班打卡' }
const recordStatusLabels: Record<string, string> = { NORMAL: '正常', ABNORMAL: '异常', REPAIRED: '已补卡', VALID: '有效', INVALID: '无效' }
const abnormalReasonLabels: Record<string, string> = { LATE: '迟到', EARLY_LEAVE: '早退' }
const workTypeLabels: Record<string, string> = { FIXED: '固定班次', FLEXIBLE: '弹性工时', FIELD: '外勤' }
const shiftStatusLabels: Record<string, string> = { SCHEDULED: '已排班', CANCELED: '已取消' }

function label(labels: Record<string, string>, value: string | null | undefined): string {
  return value ? labels[value] ?? '其他' : '--'
}

export const attendanceCheckTypeLabel = (value: string | null | undefined) => label(checkTypeLabels, value)
export const attendanceRecordStatusLabel = (value: string | null | undefined) => label(recordStatusLabels, value)
export const attendanceAbnormalReasonLabel = (value: string | null | undefined) => label(abnormalReasonLabels, value)
export const attendanceWorkTypeLabel = (value: string | null | undefined) => label(workTypeLabels, value)
export const attendanceShiftStatusLabel = (value: string | null | undefined) => label(shiftStatusLabels, value)
