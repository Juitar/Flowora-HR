import type { ApprovalTimelineItem } from './types'
import dayjs from 'dayjs'

export const transferFieldLabels: Record<string, string> = {
  name: '姓名', gender: '性别', phone: '联系电话', email: '邮箱', expectedHireDate: '预计入职日', departmentId: '目标部门', positionId: '目标职位', jobLevel: '职级', hireType: '录用类型', probationMonths: '试用期（月）', probationRatio: '试用期工资比例', directReportId: '直属汇报人', contractType: '合同类型', contractExpireDate: '合同到期日', salaryAccountId: '薪资账套', baseSalary: '基本工资', positionAllowance: '岗位津贴', performanceBase: '绩效基数', socialSecurityBase: '社保基数', socialSecurityRate: '社保缴费比例', housingFundBase: '公积金基数', housingFundRate: '公积金缴费比例', workLocation: '工作地点', employeeId: '员工', probationStartDate: '试用开始日期', probationEndDate: '试用结束日期', performanceEvaluation: '绩效评价', resultType: '转正结果', extendedProbationEnd: '延长试用至', newBaseSalary: '调整后基本工资', newDeptId: '目标部门', newPositionId: '目标职位', oldDeptId: '原部门', oldPositionId: '原职位', oldJobLevel: '原职级', newJobLevel: '目标职级', oldReportId: '原汇报人', newReportId: '新汇报人', salaryAdjustment: '薪资调整', effectiveDate: '生效日期', transferReason: '调岗原因', resignDate: '离职日期', resignReason: '离职原因', resignType: '离职类型', handoverPersonId: '交接人', handoverNote: '交接备注', detailReason: '详细说明', effectiveDepartmentId: '生效部门',
}

const resignationTypeLabels: Record<string, string> = { VOLUNTARY: '主动离职', INVOLUNTARY: '非自愿离职' }
const timelineStatusLabels: Record<string, string> = { RUNNING: '审批中', APPROVED: '完成', REJECTED: '已驳回', CANCELLED: '已撤回', TERMINATED: '已终止', PENDING: '待处理' }
const hireTypeLabels: Record<string, string> = { '1': '全职', '2': '兼职', '3': '实习' }
const contractTypeLabels: Record<string, string> = { '1': '固定期限合同', '2': '无固定期限合同', '3': '以完成一定工作任务为期限' }
const regularizationResultLabels: Record<string, string> = { '1': '转正', '2': '延长试用', '3': '不通过' }
const transferStatusLabels: Record<number, string> = { 0: '草稿', 1: '审批中', 2: '已通过', 3: '已拒绝', 4: '已撤回', 5: '已生效', 6: '已放弃', 7: '已过期' }
const taskStatusLabels: Record<string, string> = { PENDING: '待处理', PROCESSING: '处理中', RUNNING: '处理中', SUCCESS: '已完成', SUCCEEDED: '已完成', FAILED: '失败', CANCELLED: '已取消' }

export function transferFieldLabel(key: string) { return transferFieldLabels[key] ?? '业务字段' }
const dateFields = new Set(['expectedHireDate', 'contractExpireDate', 'probationStartDate', 'probationEndDate', 'extendedProbationEnd', 'effectiveDate', 'resignDate'])
const currencyFields = new Set(['baseSalary', 'positionAllowance', 'performanceBase', 'socialSecurityBase', 'housingFundBase', 'newBaseSalary', 'salaryAdjustment'])
const percentageFields = new Set(['probationRatio', 'socialSecurityRate', 'housingFundRate'])

export function formatDisplayDate(value?: string | null): string {
  return value && dayjs(value).isValid() ? dayjs(value).format('YYYY-MM-DD') : '--'
}

export function formatDisplayDateTime(value?: string | null): string {
  return value && dayjs(value).isValid() ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--'
}

export function formatCurrency(value: unknown): string {
  const amount = typeof value === 'number' ? value : Number(value)
  return Number.isFinite(amount) ? new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY', minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(amount) : '--'
}

export function transferStatusLabel(value: number): string {
  return transferStatusLabels[value] ?? `状态 ${value}`
}

export function taskStatusLabel(value?: string | null): string {
  return value ? taskStatusLabels[value] ?? value : '--'
}

function formatPercentage(value: unknown): string {
  const ratio = typeof value === 'number' ? value : Number(value)
  if (!Number.isFinite(ratio)) return '--'
  return `${new Intl.NumberFormat('zh-CN', { maximumFractionDigits: 2 }).format(Math.abs(ratio) <= 1 ? ratio * 100 : ratio)}%`
}

export function transferFieldValue(key: string, value: unknown) {
  if (value == null || value === '') return '--'
  if (dateFields.has(key) && typeof value === 'string') return formatDisplayDate(value)
  if (currencyFields.has(key)) return formatCurrency(value)
  if (percentageFields.has(key)) return formatPercentage(value)
  if (key === 'resignType' && typeof value === 'string') return resignationTypeLabels[value] ?? value
  if (key === 'gender') return Number(value) === 1 ? '男' : Number(value) === 2 ? '女' : String(value)
  if (key === 'hireType') return hireTypeLabels[String(value)] ?? String(value)
  if (key === 'contractType') return contractTypeLabels[String(value)] ?? String(value)
  if (key === 'resultType') return regularizationResultLabels[String(value)] ?? String(value)
  return typeof value === 'object' ? JSON.stringify(value) : String(value)
}
export function timelineDescription(item: ApprovalTimelineItem) { const status = timelineStatusLabels[item.status] ?? item.status; return [item.approverName, status, item.comment].filter(Boolean).join(' · ') || status }
export function timelineStepStatus(status: string): 'finish' | 'error' | 'process' | 'wait' { if (status === 'APPROVED') return 'finish'; if (['REJECTED', 'CANCELLED', 'TERMINATED'].includes(status)) return 'error'; if (['RUNNING', 'PENDING'].includes(status)) return 'process'; return 'wait' }
