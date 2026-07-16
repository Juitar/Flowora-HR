import type { PageResult } from '../../shared/types/api'

export type AccountStatus = 'ACTIVE' | 'LOCKED' | 'DISABLED' | 'PASSWORD_EXPIRED'

export interface Account {
  userId: string
  employeeId: string | null
  employeeNo: string
  realName: string
  email?: string
  mobile?: string
  status: AccountStatus
  firstLogin: boolean
  failedLoginCount: number
  lockedUntil?: string
  lastLoginTime?: string
  lastLoginIp?: string
  tokenVersion: number
}

export type AccountPage = PageResult<Account>
