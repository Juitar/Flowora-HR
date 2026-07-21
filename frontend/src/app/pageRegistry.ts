import { createElement, type ReactNode } from 'react'
import {
  ApartmentOutlined,
  AuditOutlined,
  BarChartOutlined,
  CalendarOutlined,
  DollarOutlined,
  FileTextOutlined,
  HomeOutlined,
  SafetyCertificateOutlined,
  SettingOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons'

export type PageKind = 'overview' | 'workspace' | 'detail' | 'form' | 'profile' | 'reports' | 'attendance' | 'salary'

export type PageDefinition = {
  title: string
  eyebrow: string
  description: string
  kind: PageKind
  tabs?: string[]
  actions?: string[]
}

export type NavigationGroup = {
  label: string
  items: Array<{ key: string; label: string; icon: ReactNode }>
}

export const navigationGroups: NavigationGroup[] = [
  {
    label: '核心工作',
    items: [
      { key: '/dashboard', label: '今日人事', icon: createElement(HomeOutlined) },
      { key: '/organization', label: '组织与成员', icon: createElement(TeamOutlined) },
      { key: '/hr/flows', label: '人事流程', icon: createElement(FileTextOutlined) },
      { key: '/approvals', label: '审批中心', icon: createElement(AuditOutlined) },
    ],
  },
  {
    label: '时间与薪资',
    items: [
      { key: '/attendance', label: '时间与考勤', icon: createElement(CalendarOutlined) },
      { key: '/salary', label: '薪酬管理', icon: createElement(DollarOutlined) },
      { key: '/reports', label: '数据洞察', icon: createElement(BarChartOutlined) },
    ],
  },
  {
    label: '自助服务',
    items: [
      { key: '/profile', label: '个人中心', icon: createElement(UserOutlined) },
      { key: '/system', label: '系统设置', icon: createElement(SettingOutlined) },
    ],
  },
]

const page = (title: string, eyebrow: string, description: string, kind: PageKind, tabs?: string[], actions?: string[]): PageDefinition => ({
  title, eyebrow, description, kind, tabs, actions,
})

export const pages: Record<string, PageDefinition> = {
  '/dashboard': page('今日人事', 'TODAY AT WORK', '从待办、通知与个人工作节奏开始。真实摘要接口接入前，卡片保留为可替换的内容骨架。', 'overview', undefined, ['查看待办', '打开通知']),
  '/organization': page('组织与成员', 'ORGANIZATION & MEMBERS', '组织概览、员工名录和职位管理的统一入口；统计类信息等待后端聚合契约。', 'overview', ['概览', '组织架构', '员工名录', '职位管理'], ['查看组织图', '发起入职', '管理岗位']),
  '/organization/tree': page('组织架构', 'ORGANIZATION MAP', '混合组织树、节点搜索与部门详情的工作区。', 'workspace', undefined, ['搜索节点', '新增部门']),
  '/organization/employees': page('员工名录', 'EMPLOYEE DIRECTORY', '支持筛选、服务端分页、详情抽屉和允许字段编辑的页面结构。', 'workspace', undefined, ['筛选员工', '导出名录']),
  '/organization/positions': page('职位管理', 'POSITION MANAGEMENT', '维护职位目录与状态，具体写操作将在权限和接口就绪后启用。', 'workspace', undefined, ['新增职位']),
  '/hr/flows': page('人事流程', 'HR FLOWS', '入职、转正、调动与离职流程的列表入口；状态和审批由服务端编排。', 'workspace', ['全部', '入职', '转正', '调动', '离职'], ['发起入职']),
  '/hr/flows/onboarding/new': page('发起入职流程', 'ONBOARDING', '分步填写候选人、岗位与入职资料；提交动作将在流程接口接入后启用。', 'form', undefined, ['保存草稿', '下一步']),
  '/hr/flows/regularization/new': page('发起转正流程', 'REGULARIZATION', '为员工发起转正申请，员工信息可由 URL 预填。', 'form', undefined, ['保存草稿', '提交申请']),
  '/hr/flows/transfer/new': page('发起调动流程', 'JOB TRANSFER', '展示调动前后组织、岗位及生效日期的表单结构。', 'form', undefined, ['保存草稿', '提交申请']),
  '/hr/flows/resignation/new': page('发起离职流程', 'RESIGNATION', '收集离职信息、交接安排和附件，流程节点仍以服务端为准。', 'form', undefined, ['保存草稿', '提交申请']),
  '/me/resignation-intents': page('我的离职意向', 'MY REQUESTS', '员工查看、撤销并追踪本人离职意向。', 'workspace', undefined, ['新建意向']),
  '/hr/resignation-intents': page('待处理离职意向', 'HR INBOX', 'HR 审核员工提交的离职意向，并转换为正式流程。', 'workspace', undefined, ['筛选']),
  '/approvals': page('审批中心', 'APPROVAL HUB', '待办、已办和我发起的审批在同一工作台中查看；汇总与趋势数据尚待接口确认。', 'workspace', ['我的待办', '我的申请', '已处理'], ['筛选审批']),
  '/attendance': page('时间与考勤', 'TIME & ATTENDANCE', '汇集本月出勤、异常和待处理事项。包含考勤与排班模块入口。', 'attendance', ['总览', '考勤组', '工作日历'], ['查看月报', '新建排班']),
  '/attendance/groups': page('考勤组', 'ATTENDANCE GROUPS', '考勤组规则与人员范围的列表工作区。', 'workspace', undefined, ['新增考勤组']),
  '/attendance/calendar': page('工作日历', 'WORK CALENDAR', '按月查看工作日、休息日和节假日配置。', 'workspace', undefined, ['配置日期']),
  '/attendance/shifts': page('员工排班', 'SHIFT CALENDAR', '按员工、部门 and 月份组织排班数据。', 'workspace', undefined, ['安排班次']),
  '/attendance/records': page('考勤记录', 'ATTENDANCE RECORDS', '员工考勤记录、异常状态和补卡关联的查询工作区。', 'workspace', undefined, ['筛选记录']),
  '/attendance/monthly-summaries': page('考勤月报', 'MONTHLY SUMMARY', '月度汇总、生成与复核操作的结构占位。', 'workspace', undefined, ['生成月报']),
  '/salary': page('薪资总览', 'PAYROLL', '账套、算薪批次和工资条的入口页。敏感金额仅在真实权限控制后展示。', 'salary', ['总览', '账套', '薪资项', '批次'], ['新建薪资批次']),
  '/salary/accounts': page('薪资账套', 'PAYROLL ACCOUNTS', '管理薪资账套、状态和适用人员范围。', 'workspace', undefined, ['新建账套']),
  '/salary/batches': page('薪资批次', 'PAYROLL BATCHES', '按月和状态追踪算薪批次、尝试记录与审批进度。', 'workspace', undefined, ['新建批次']),
  '/reports': page('数据洞察', 'DATA INSIGHTS', 'HR、部门、考勤、薪资与决策看板共用的分析容器。', 'reports', ['HR 看板', '部门看板', '考勤报表', '薪资成本', '决策看板'], ['导出报表']),
  '/profile': page('个人中心', 'MY PROFILE', '本人档案、考勤、工资条与账户安全的聚合页面。', 'profile', ['概览', '资料', '考勤', '工资条', '安全']),
  '/system': page('系统设置', 'SYSTEM SETTINGS', '参数、字典、日志、任务和权限相关页面的系统入口。', 'overview', ['总览', '参数', '字典', '审计日志', '登录日志', '定时任务'], ['管理字典']),
  '/system/users': page('用户管理', 'USER ADMINISTRATION', '用户查询、状态和角色分配的页面骨架；真实命令以认证与权限契约为准。', 'workspace', undefined, ['筛选用户']),
  '/system/roles': page('角色与权限', 'ROLE GOVERNANCE', '固定角色列表和权限配置入口。', 'workspace', undefined, ['查看角色']),
  '/system/field-permissions': page('字段权限', 'FIELD POLICIES', '展示字段可见、脱敏、只读与可编辑的策略矩阵。', 'workspace', undefined, ['选择角色']),
  '/system/dictionaries': page('数据字典', 'DICTIONARIES', '字典分类、字典项和状态维护的工作区。', 'workspace', undefined, ['新增字典']),
}

export const dynamicPages: Record<string, PageDefinition> = {
  flowDetail: page('流程详情', 'FLOW DETAIL', '展示流程基础信息、业务摘要、时间线与附件。', 'detail', ['流程详情', '时间线']),
  salaryItems: page('薪资项配置', 'SALARY ITEMS', '在指定薪资账套下维护薪资项和计算规则。', 'workspace', undefined, ['新增薪资项']),
  salaryBatchDetail: page('薪资批次详情', 'BATCH DETAIL', '批次明细、算薪尝试与审批进度的详情容器。', 'detail', ['明细', '算薪尝试', '审批']),
  roleDetail: page('角色详情', 'ROLE DETAIL', '菜单、按钮、字段及数据范围配置的详情页。', 'detail', ['菜单权限', '按钮权限', '字段权限', '数据范围']),
}
