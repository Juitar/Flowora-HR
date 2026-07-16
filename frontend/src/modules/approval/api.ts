import { httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'
import type {
  InstancePage,
  ProcessDefinition,
  ProcessDetail,
  ProcessOutboxEvent,
  ProcessOutboxEventPage,
  ProcessOutboxStatus,
  ProcessStatisticsSummary,
  ProcessStatisticsTrend,
  TaskPage,
} from './types'

export interface ApprovalFilters {
  processType?: string
  status?: string
  keyword?: string
  dateFrom?: string
  dateTo?: string
}

export interface ProcessOutboxFilters {
  status?: ProcessOutboxStatus
  eventType?: string
}

async function data<T>(request: Promise<{ data: Result<T> }>): Promise<T> {
  return (await request).data.data
}

export const approvalApi = {
  definitions: () => data<ProcessDefinition[]>(httpClient.get('/process/definitions')),
  statisticsSummary: (days: number) => data<ProcessStatisticsSummary>(
    httpClient.get('/process/statistics/summary', { params: { days } }),
  ),
  statisticsTrend: (days: number) => data<ProcessStatisticsTrend>(
    httpClient.get('/process/statistics/trend', { params: { days } }),
  ),
  pending: (page: number, pageSize: number, filters: ApprovalFilters) => data<TaskPage>(
    httpClient.get('/process/tasks/my-pending', { params: { page, pageSize, ...filters } }),
  ),
  completed: (page: number, pageSize: number, filters: ApprovalFilters) => data<TaskPage>(
    httpClient.get('/process/tasks/my-completed', { params: { page, pageSize, ...filters } }),
  ),
  mine: (page: number, pageSize: number, filters: ApprovalFilters) => data<InstancePage>(
    httpClient.get('/process/instances/my', { params: { page, pageSize, ...filters } }),
  ),
  detail: (instanceId: string) => data<ProcessDetail>(httpClient.get(`/process/instances/${instanceId}`)),
  approve: (taskId: string, version: number, comment: string) => data<ProcessDetail>(
    httpClient.post(`/process/tasks/${taskId}/approve`, { version, comment, requestId: crypto.randomUUID() }),
  ),
  reject: (taskId: string, version: number, comment: string) => data<ProcessDetail>(
    httpClient.post(`/process/tasks/${taskId}/reject`, { version, comment, requestId: crypto.randomUUID() }),
  ),
  cancel: (instanceId: string, version: number, reason: string) => data<ProcessDetail>(
    httpClient.post(`/process/instances/${instanceId}/cancel`, { version, reason, requestId: crypto.randomUUID() }),
  ),
  urge: (taskId: string, comment: string) => data<ProcessDetail>(
    httpClient.post(`/process/tasks/${taskId}/urge`, { comment, requestId: crypto.randomUUID() }),
  ),
  outboxEvents: (page: number, pageSize: number, filters: ProcessOutboxFilters) =>
    data<ProcessOutboxEventPage>(
      httpClient.get('/process/outbox-events', { params: { page, pageSize, ...filters } }),
    ),
  retryOutboxEvent: (id: string) => data<ProcessOutboxEvent>(
    httpClient.post(`/process/outbox-events/${id}/retry`),
  ),
}
