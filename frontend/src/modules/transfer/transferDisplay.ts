import type { ApprovalTimelineItem } from './types'

export const transferFieldLabels: Record<string, string> = {
  name: '姓名', gender: '性别', phone: '联系电话', email: '邮箱', expectedHireDate: '预计入职日', departmentId: '目标部门', positionId: '目标职位', jobLevel: '职级', hireType: '录用类型', probationMonths: '试用期（月）', probationRatio: '试用期工资比例', directReportId: '直属汇报人', contractType: '合同类型', contractExpireDate: '合同到期日', salaryAccountId: '薪资账套', baseSalary: '基本工资', positionAllowance: '岗位津贴', performanceBase: '绩效基数', socialSecurityBase: '社保基数', socialSecurityRate: '社保缴费比例', housingFundBase: '公积金基数', housingFundRate: '公积金缴费比例', workLocation: '工作地点', employeeId: '员工', probationStartDate: '试用开始日期', probationEndDate: '试用结束日期', performanceEvaluation: '绩效评价', resultType: '转正结果', extendedProbationEnd: '延长试用至', newBaseSalary: '调整后基本工资', newDeptId: '目标部门', newPositionId: '目标职位', oldDeptId: '原部门', oldPositionId: '原职位', oldJobLevel: '原职级', newJobLevel: '目标职级', oldReportId: '原汇报人', newReportId: '新汇报人', salaryAdjustment: '薪资调整', effectiveDate: '生效日期', transferReason: '调岗原因', resignDate: '离职日期', resignReason: '离职原因', resignType: '离职类型', handoverPersonId: '交接人', handoverNote: '交接备注', detailReason: '详细说明', effectiveDepartmentId: '生效部门',
}

const resignationTypeLabels: Record<string, string> = { VOLUNTARY: '主动离职', INVOLUNTARY: '非自愿离职' }
const timelineStatusLabels: Record<string, string> = { RUNNING: '审批中', APPROVED: '完成', REJECTED: '已驳回', CANCELLED: '已撤回', TERMINATED: '已终止', PENDING: '待处理' }
const hireTypeLabels: Record<string, string> = { '1': '全职', '2': '兼职', '3': '实习' }
const contractTypeLabels: Record<string, string> = { '1': '固定期限合同', '2': '无固定期限合同', '3': '以完成一定工作任务为期限' }
const regularizationResultLabels: Record<string, string> = { '1': '转正', '2': '延长试用', '3': '不通过' }

export function transferFieldLabel(key: string) { return transferFieldLabels[key] ?? '业务字段' }
export function transferFieldValue(key: string, value: unknown) { if (value == null || value === '') return '--'; if (key === 'resignType' && typeof value === 'string') return resignationTypeLabels[value] ?? value; if (key === 'gender') return Number(value) === 1 ? '男' : Number(value) === 2 ? '女' : String(value); if (key === 'hireType') return hireTypeLabels[String(value)] ?? String(value); if (key === 'contractType') return contractTypeLabels[String(value)] ?? String(value); if (key === 'resultType') return regularizationResultLabels[String(value)] ?? String(value); return typeof value === 'object' ? JSON.stringify(value) : String(value) }
export function timelineDescription(item: ApprovalTimelineItem) { const status = timelineStatusLabels[item.status] ?? item.status; return [item.approverName, status, item.comment].filter(Boolean).join(' · ') || status }
export function timelineStepStatus(status: string): 'finish' | 'error' | 'process' | 'wait' { if (status === 'APPROVED') return 'finish'; if (['REJECTED', 'CANCELLED', 'TERMINATED'].includes(status)) return 'error'; if (['RUNNING', 'PENDING'].includes(status)) return 'process'; return 'wait' }
