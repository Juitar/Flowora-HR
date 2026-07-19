import type { PageResult } from '../../shared/types/api'

export type AllowedAction = 'APPROVE' | 'REJECT' | 'CANCEL' | 'URGE'

export interface UrgePolicy {
  usedTimes: number
  maxTimes: number
  lastUrgedAt?: string
  nextUrgeAt?: string
}

export interface ProcessTask {
  taskId: string
  instanceId: string
  nodeKey: string
  nodeName: string
  title: string
  processType: string
  applicantSummary: string
  submittedAt: string
  dueTime?: string
  status: string
  version: number
  allowedActions: AllowedAction[]
  urgePolicy: UrgePolicy
}

export interface ProcessDefinition {
  processType: string
  displayName: string
  available: boolean
  nodes: Array<{ key: string; name: string; approverSource: string }>
}

export interface ProcessInstance {
  instanceId: string
  title: string
  processType: string
  businessKey: string
  status: string
  version: number
  submittedAt: string
  completedAt?: string
  allowedActions: AllowedAction[]
}

export interface ProcessHistory {
  historyId: string
  taskId?: string
  action: string
  operatorName: string
  comment?: string
  fromStatus?: string
  toStatus: string
  operatedAt: string
}

export interface ProcessApprovalActor {
  userId: string
  employeeId: string
  displayName: string
}

export interface ProcessCurrentApproval {
  mode: 'ASSIGNED' | 'CANDIDATE_POOL'
  approvers: ProcessApprovalActor[]
}

export interface ProcessDetail extends ProcessInstance {
  businessSummary?: string
  applicantSummary: string
  currentTask?: ProcessTask
  currentApproval?: ProcessCurrentApproval | null
  history: ProcessHistory[]
}

export type TaskPage = PageResult<ProcessTask>
export type InstancePage = PageResult<ProcessInstance>

export type ProcessOutboxStatus = 'PENDING' | 'PROCESSING' | 'PUBLISHED' | 'FAILED' | 'DEAD'

export interface ProcessOutboxEvent {
  id: string
  eventId: string
  aggregateType: string
  aggregateId: string
  eventType: string
  status: ProcessOutboxStatus
  retryCount: number
  nextRetryTime: string | null
  publishedAt: string | null
  errorType: string | null
  manualRetryCount: number
  lastManualRetryBy: string | null
  lastManualRetryAt: string | null
  createTime: string
  updateTime: string
}

export type ProcessOutboxEventPage = PageResult<ProcessOutboxEvent>

export interface ProcessStatusCount {
  status: string
  count: number
}

export interface ProcessCategoryCount {
  processType: string
  count: number
}

export interface ProcessStatisticsSummary {
  periodDays: number
  fromDate: string
  toDate: string
  pendingTaskCount: number
  handledTaskCount: number
  submittedInstanceCount: number
  completedInstanceCount: number
  handledTaskStatusCounts: ProcessStatusCount[]
  submittedInstanceStatusCounts: ProcessStatusCount[]
  pendingByProcessType: ProcessCategoryCount[]
  submittedByProcessType: ProcessCategoryCount[]
}

export interface ProcessTrendPoint {
  date: string
  submittedInstances: number
  handledTasks: number
  approvedTasks: number
  rejectedTasks: number
  cancelledTasks: number
}

export interface ProcessStatisticsTrend {
  periodDays: number
  fromDate: string
  toDate: string
  points: ProcessTrendPoint[]
}
