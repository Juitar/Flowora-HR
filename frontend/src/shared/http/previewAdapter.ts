import type { AxiosResponse, InternalAxiosRequestConfig } from 'axios'

// Local preview only: never forwards requests or pretends that business writes succeeded.
export async function previewAdapter(config: InternalAxiosRequestConfig): Promise<AxiosResponse> {
  const url = config.url ?? ''
  const method = config.method?.toLowerCase() ?? 'get'
  const month = new Date().toISOString().slice(0, 7)
  const page = (records: unknown[] = []) => ({ records, total: records.length, page: 1, pageSize: 20 })
  const profile = { employeeId: 'demo-1', employeeNo: 'DEMO001', status: 1, hireDate: '2023-03-06', version: 1, personalInfo: { name: '林晓', email: 'lin@example.test', phone: '138****0000' }, workInfo: { jobLevel: 'P5', workLocation: '上海' } }
  const attendance = { month, records: [], leaveBalances: [{ leaveType: 'ANNUAL', totalHours: 80, usedHours: 16, remainingHours: 64 }], monthlySummary: { scheduledWorkDays: 22, actualWorkDays: 20, lateCount: 0, leaveDays: 1, overtimeHours: 4 } }
  const notices = [{ id: '1', businessType: '公司动态', title: '欢迎体验 Flowora HR', content: '这里展示的是本地模拟数据。', priority: 'NORMAL', readStatus: 'UNREAD' }, { id: '2', businessType: '提醒', title: '本月考勤月报已更新', content: '可前往个人中心查看。', priority: 'NORMAL', readStatus: 'READ' }]
  const employees = [{ id: '1', employeeNo: 'DEMO001', name: '林晓', departmentId: 'd1', departmentName: '产品研发部', positionId: 'p1', positionName: '产品经理', jobLevel: 'P5', status: 1, hireDate: '2023-03-06' }, { id: '2', employeeNo: 'DEMO002', name: '陈晨', departmentId: 'd1', departmentName: '产品研发部', positionId: 'p2', positionName: '软件工程师', jobLevel: 'P4', status: 1, hireDate: '2024-05-20' }]
  const department = { id: 'd1', name: '产品研发部', code: 'RD', level: 1, managerName: '林晓', sortOrder: 1, employeeCount: 2, children: [] }
  const fieldPermissions = { viewableFields: [], editableFields: [], readonlyFields: [], flowRequiredFields: [] }
  let data: unknown
  const body = typeof config.data === 'string' ? JSON.parse(config.data || '{}') : config.data ?? {}
  const ai = url.startsWith('/v1/ai/') ? (await import('../../modules/ai/demo')).demoAi : null
  const sessionMatch = url.match(/^\/v1\/ai\/sessions\/([^/]+)$/)
  const messagesMatch = url.match(/^\/v1\/ai\/sessions\/([^/]+)\/messages$/)
  const messageMatch = url.match(/^\/v1\/ai\/messages\/([^/]+)$/)
  if (url === '/v1/ai/capabilities') data = { route: config.params?.route ?? '/dashboard', tools: [], availableActions: [], contextVersion: 1, navigationSuggestions: [], suggestedQuestions: [] }
  else if (url === '/v1/ai/page-suggestions' && method === 'post') data = { route: body.route, contextVersion: body.context?.contextVersion ?? 1, suggestions: ['今天有哪些待办？', '我的考勤情况如何？', '介绍一下组织'].map((text) => ({ type: 'ASK', text, route: body.route, requiredPermission: '' })) }
  else if (url === '/v1/ai/sessions' && method === 'get') data = page(ai!.sessions())
  else if (url === '/v1/ai/sessions' && method === 'post') data = ai!.create(body.title ?? '新会话')
  else if (sessionMatch && method === 'patch') data = ai!.update(sessionMatch[1], body.title, body.status)
  else if (messagesMatch && method === 'get') data = page(ai!.messages(messagesMatch[1]))
  else if (messageMatch && method === 'get') { data = ai!.message(messageMatch[1]); if (!data) throw new Error('演示消息不存在') }
  else if (/^\/v1\/ai\/messages\/[^/]+\/(feedback|cancel)$/.test(url) && method === 'post') data = null
  else if (url === '/v1/ai/todos' && method === 'post') data = { approvals: [], warnings: [] }
  else if (method !== 'get') throw new Error('本地预览仅支持查看，业务操作未提交')
  else if (url === '/profile/me/dashboard') data = { profile, attendance, payslips: [] }
  else if (url === '/profile/me') data = profile
  else if (url === '/profile/me/attendance') data = attendance
  else if (url === '/profile/me/payslips' || url === '/profile/me/security/login-logs') data = []
  else if (url === '/notifications/messages') data = notices
  else if (url === '/notifications/messages/unread-count') data = 1
  else if (url === '/v1/departments/tree') data = [department]
  else if (url === '/v1/organization/tree') data = { nodes: [{ nodeId: 'd1', nodeType: 'DEPARTMENT', businessId: 'd1', name: '产品研发部', departmentManager: false, hasChildren: false, childDepartmentCount: 0, directEmployeeCount: 2, totalEmployeeCount: 2, children: [] }], dataVersion: '1' }
  else if (url === '/v1/employees') data = { ...page(employees), fieldPermissions }
  else if (url === '/v1/positions') data = [{ id: 'p1', name: '产品经理', sequence: '产品', departmentId: 'd1', departmentName: '产品研发部', levelRange: 'P4-P6', defaultProbation: 3, createTime: '2024-01-01' }]
  else if (url === '/attendance/overview') data = { summaryMonth: month, monthlyEmployeeCount: 48, actualWorkDays: 21, lateCount: 2, earlyLeaveCount: 0, absenceDays: 0, leaveDays: 4, overtimeHours: 18, statusDistribution: [{ status: 'NORMAL', value: 46 }, { status: 'ABNORMAL', value: 2 }], anomalyTrend: [], leaveTypeDistribution: [] }
  else if (url === '/salary/overview') data = { salaryMonth: month, batchCount: 1, employeeCount: 48, totalGrossSalary: 620000, totalDeduction: 50000, totalTax: 30000, totalNetSalary: 540000, statusDistribution: [], netSalaryTrend: [], costTrend: [], itemComposition: [], salaryChangeDistribution: [] }
  else if (url === '/process/definitions') data = []
  else if (url === '/process/statistics/trend') data = { periodDays: 30, fromDate: month + '-01', toDate: new Date().toISOString(), points: [] }
  else if (url === '/process/statistics/summary') data = { periodDays: 30, fromDate: month + '-01', toDate: new Date().toISOString(), submittedInstanceStatusCounts: [], handledTaskStatusCounts: [], pendingByProcessType: [], submittedByProcessType: [], pendingTaskCount: 0, handledTaskCount: 0, submittedInstanceCount: 0, completedInstanceCount: 0 }
  else if (url === '/v1/organization/nodes/search' || url === '/attendance/work-calendar' || url === '/sys/roles' || url === '/sys/permissions/tree' || url.startsWith('/admin/system/') || url.startsWith('/admin/notifications/') || url === '/v1/transfers/references/departments' || url === '/v1/transfers/references/job-transfer-departments') data = []
  else if (url.startsWith('/reports/dashboard/')) data = { data: url.endsWith('/department') ? [] : url.endsWith('/decision') ? { month, costCaliber: 'GROSS', abnormalSalaryBatchCount: 0, departmentCosts: [], salaryTrend: [], employeeTrend: [] } : { month, metrics: { employeeCount: 48, attendanceRate: 96 } }, dataQualityStatus: 'VALID', dataAsOf: new Date().toISOString(), qualityIssueCount: 0, fallbackUsed: false }
  else if (url.startsWith('/reports/') && !url.includes('data-quality')) data = { data: { headers: [], sensitiveColumns: [], page: page() }, dataQualityStatus: 'VALID', dataAsOf: new Date().toISOString(), qualityIssueCount: 0, fallbackUsed: false }
  else if (url.startsWith('/attendance/') || url.startsWith('/salary/') || url.startsWith('/process/') || url.startsWith('/v1/transfers') || url.startsWith('/v1/resignation-intents') || url.startsWith('/sys/users') || url.startsWith('/reports/data-quality') || url === '/v1/ai/sessions' || url === '/v1/ai/action-drafts') data = page()
  else throw new Error(`本地预览暂未提供该接口：${url}`)
  return { data: { code: 0, message: '本地模拟数据', data }, status: 200, statusText: 'OK', headers: {}, config }
}
