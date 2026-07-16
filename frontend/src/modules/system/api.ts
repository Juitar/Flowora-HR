import { httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'
import type { AccountPage, AccountStatus } from './types'

export type SystemConfig = { id: string; configKey: string; configValue: string; configName: string; configGroup: string; valueType: string; editable: boolean; remark?: string }
export type DictType = { id: string; dictCode: string; dictName: string; enabled: boolean; remark?: string }
export type Job = { id: string; jobCode: string; jobName: string; cronExpression: string; enabled: boolean; remark?: string }
export type AuditLog = { id: string; operatorName?: string; module?: string; operation?: string; businessType?: string; operationStatus?: string; clientIp?: string; createTime?: string; errorMessage?: string }
export type LoginLog = { id: string; employeeNo?: string; loginIp?: string; userAgent?: string; loginResult?: string; failReason?: string; loginTime?: string }

export const systemApi = {
  async configs() { return unwrap<SystemConfig[]>(httpClient.get('/admin/system/configs')) },
  async updateConfig(id: string, value: string) { return unwrap<SystemConfig>(httpClient.put(`/admin/system/configs/${id}`, value, { headers: { 'Content-Type': 'application/json' } })) },
  async dicts() { return unwrap<DictType[]>(httpClient.get('/admin/system/dicts')) },
  async jobs() { return unwrap<Job[]>(httpClient.get('/admin/system/jobs')) },
  async setJobEnabled(id: string, enabled: boolean) { await unwrap<null>(httpClient.put(`/admin/system/jobs/${id}/enabled`, { enabled })) },
  async triggerJob(id: string) { await unwrap<null>(httpClient.post(`/admin/system/jobs/${id}/trigger`)) },
  async auditLogs() { return unwrap<AuditLog[]>(httpClient.get('/admin/system/audit-logs')) },
  async loginLogs() { return unwrap<LoginLog[]>(httpClient.get('/admin/system/login-logs')) },
}

export const accountApi = {
  list: (page: number, pageSize: number, status?: string, keyword?: string) => unwrap<AccountPage>(
    httpClient.get('/sys/users', { params: { page, pageSize, status, keyword } }),
  ),
  unlock: (userId: string) => unwrap<{ userId: string; status: AccountStatus; tokenVersion: number }>(
    httpClient.post(`/sys/users/${userId}/unlock`),
  ),
  disable: (userId: string) => unwrap<{ userId: string; status: AccountStatus; tokenVersion: number }>(
    httpClient.post(`/sys/users/${userId}/disable`),
  ),
  enable: (userId: string) => unwrap<{ userId: string; status: AccountStatus; tokenVersion: number }>(
    httpClient.post(`/sys/users/${userId}/enable`),
  ),
  resetPassword: (userId: string, newPassword: string) => unwrap<{ userId: string; status: AccountStatus; tokenVersion: number }>(
    httpClient.put(`/sys/users/${userId}/password`, { newPassword }),
  ),
}

async function unwrap<T>(request: Promise<{ data: Result<T> }>): Promise<T> { return (await request).data.data }
