import { httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'

export type SystemConfig = { id: string; configKey: string; configValue: string; configName: string; configGroup: string; valueType: string; editable: boolean; remark?: string }
export type DictType = { id: string; dictCode: string; dictName: string; enabled: boolean; remark?: string }
export type DictTypePayload = { dictCode: string; dictName: string; enabled: boolean; remark?: string }
export type DictItem = { id: string; dictTypeId: string; itemLabel: string; itemValue: string; sortOrder: number; enabled: boolean; remark?: string }
export type DictItemPayload = { itemLabel: string; itemValue: string; sortOrder: number; enabled: boolean; remark?: string }
export type Job = { id: string; jobCode: string; jobName: string; cronExpression: string; enabled: boolean; remark?: string }
export type JobLog = { id: string; jobId: string; jobCode: string; startTime?: string; endTime?: string; durationMs?: number; executeStatus?: string; errorMessage?: string; triggerType?: string }
export type AuditLog = { id: string; operatorName?: string; module?: string; operation?: string; businessType?: string; operationStatus?: string; clientIp?: string; createTime?: string; errorMessage?: string }
export type LoginLog = { id: string; employeeNo?: string; loginIp?: string; userAgent?: string; loginResult?: string; failReason?: string; loginTime?: string }
export type NotificationChannel = 'IN_APP' | 'EMAIL' | 'ALL'
export type NotificationTemplate = { id: string; templateCode: string; templateName: string; channel: NotificationChannel; titleTemplate: string; contentTemplate: string; variablesSchema?: string | null; enabled: boolean }
export type NotificationTemplatePayload = Omit<NotificationTemplate, 'id'>
export type NotificationSendLog = { id: string; messageId: string; receiverUserId: string; channel: string; targetAddress?: string | null; sendStatus: string; retryCount: number; nextRetryTime?: string | null; errorMessage?: string | null; sentTime?: string | null }

export const systemApi = {
  async configs() { return unwrap<SystemConfig[]>(httpClient.get('/admin/system/configs')) },
  async updateConfig(id: string, value: string) { return unwrap<SystemConfig>(httpClient.put(`/admin/system/configs/${id}`, value, { headers: { 'Content-Type': 'application/json' } })) },
  async dicts() { return unwrap<DictType[]>(httpClient.get('/admin/system/dicts')) },
  async createDict(payload: DictTypePayload) { return unwrap<DictType>(httpClient.post('/admin/system/dicts', payload)) },
  async updateDict(id: string, payload: DictTypePayload) { return unwrap<DictType>(httpClient.put(`/admin/system/dicts/${id}`, payload)) },
  async dictItems(dictCode: string) { return unwrap<DictItem[]>(httpClient.get(`/system/dicts/${encodeURIComponent(dictCode)}`)) },
  async createDictItem(dictId: string, payload: DictItemPayload) { return unwrap<DictItem>(httpClient.post(`/admin/system/dicts/${dictId}/items`, payload)) },
  async updateDictItem(id: string, payload: DictItemPayload) { return unwrap<DictItem>(httpClient.put(`/admin/system/dict-items/${id}`, payload)) },
  async jobs() { return unwrap<Job[]>(httpClient.get('/admin/system/jobs')) },
  async setJobEnabled(id: string, enabled: boolean) { await unwrap<null>(httpClient.put(`/admin/system/jobs/${id}/enabled`, { enabled })) },
  async triggerJob(id: string) { await unwrap<null>(httpClient.post(`/admin/system/jobs/${id}/trigger`)) },
  async jobLogs() { return unwrap<JobLog[]>(httpClient.get('/admin/system/job-logs')) },
  async auditLogs() { return unwrap<AuditLog[]>(httpClient.get('/admin/system/audit-logs')) },
  async loginLogs() { return unwrap<LoginLog[]>(httpClient.get('/admin/system/login-logs')) },
  async notificationTemplates() { return unwrap<NotificationTemplate[]>(httpClient.get('/admin/notifications/templates')) },
  async createNotificationTemplate(payload: NotificationTemplatePayload) { return unwrap<NotificationTemplate>(httpClient.post('/admin/notifications/templates', payload)) },
  async updateNotificationTemplate(id: string, payload: NotificationTemplatePayload) { return unwrap<NotificationTemplate>(httpClient.put(`/admin/notifications/templates/${id}`, payload)) },
  async notificationSendLogs() { return unwrap<NotificationSendLog[]>(httpClient.get('/admin/notifications/send-logs')) },
  async retryNotificationSendLog(id: string) { await unwrap<null>(httpClient.post(`/admin/notifications/send-logs/${id}/retry`)) },
}

async function unwrap<T>(request: Promise<{ data: Result<T> }>): Promise<T> { return (await request).data.data }
