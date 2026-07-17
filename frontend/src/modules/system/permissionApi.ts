import { httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'

export type AccountStatus = 'ACTIVE' | 'DISABLED' | 'LOCKED' | 'PASSWORD_EXPIRED'
export type Account = {
  userId: string
  employeeId?: string | null
  employeeNo?: string | null
  realName?: string | null
  email?: string | null
  mobile?: string | null
  status: AccountStatus
  firstLogin: boolean
  failedLoginCount: number
  lockedUntil?: string | null
  lastLoginTime?: string | null
  lastLoginIp?: string | null
  tokenVersion: number
}
export type AccountPage = { total: number; page: number; pageSize: number; records: Account[] }
export type Role = { id: string; roleCode: string; roleName: string; dataScope: string; description?: string | null; permissionVersion: number }
export type RoleDetail = { role: Role; permissionIds: string[] }
export type PermissionNode = { id: string; parentId?: string | null; permissionCode: string; permissionName: string; permissionType: string; moduleCode: string; path?: string | null; httpMethod?: string | null; sortOrder: number; children: PermissionNode[] }

export const permissionApi = {
  async accounts(params: { page: number; pageSize: number; status?: string; keyword?: string }): Promise<AccountPage> {
    return unwrap<AccountPage>(httpClient.get('/sys/users', { params }))
  },
  async resetPassword(id: string, newPassword: string): Promise<void> { await unwrap(httpClient.put(`/sys/users/${id}/password`, { newPassword })) },
  async setAccountStatus(id: string, action: 'enable' | 'disable' | 'unlock'): Promise<void> { await unwrap(httpClient.post(`/sys/users/${id}/${action}`)) },
  async roles(): Promise<Role[]> { return unwrap<Role[]>(httpClient.get('/sys/roles')) },
  async role(id: string): Promise<RoleDetail> { return unwrap<RoleDetail>(httpClient.get(`/sys/roles/${id}`)) },
  async permissionTree(): Promise<PermissionNode[]> { return unwrap<PermissionNode[]>(httpClient.get('/sys/permissions/tree')) },
  async saveRolePermissions(id: string, permissionIds: string[], version: number): Promise<void> {
    await unwrap(httpClient.put(`/sys/roles/${id}/permissions`, { permissionIds, version, requestId: crypto.randomUUID() }))
  },
}

async function unwrap<T = null>(request: Promise<{ data: Result<T> }>): Promise<T> { return (await request).data.data }
