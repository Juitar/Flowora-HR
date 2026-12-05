import { create } from 'zustand'
import { authApi } from './api'
import { tokenStorage } from '../../shared/auth/tokenStorage'
import { broadcastLogout } from '../../shared/auth/sessionEvents'
import type { AuthUser, ChangePasswordRequest, LoginRequest, PermissionMenu } from './types'
import { navigationGroups } from '../../app/pageRegistry'

type AuthState = {
  initialized: boolean
  loading: boolean
  user: AuthUser | null
  roles: string[]
  permissions: string[]
  menus: PermissionMenu[]
  dataScope: string | null
  permissionVersion: number
  forceChangePassword: boolean
  initialize: () => Promise<void>
  login: (request: LoginRequest) => Promise<void>
  logout: () => Promise<void>
  changePassword: (request: ChangePasswordRequest) => Promise<void>
  clear: () => void
}

const emptyState = {
  user: null,
  roles: [],
  permissions: [],
  menus: [],
  dataScope: null,
  permissionVersion: 0,
  forceChangePassword: false,
}

const localPreview = import.meta.env.DEV && import.meta.env.MODE === 'demo'
const previewMenus: PermissionMenu[] = navigationGroups.flatMap((group) => group.items.map((item) => ({
  id: item.key, permissionCode: '', name: item.label, path: item.key,
  component: null, icon: null, sortOrder: 0, children: [],
})))
const previewState = {
  user: { userId: 'preview', employeeId: null, employeeNo: 'preview', realName: '本地预览', tokenVersion: 0 },
  roles: ['PREVIEW'], permissions: ['process:instance:view', 'process:task:list', 'process:outbox:manage', 'att:leave:apply', 'att:overtime:apply', 'att:repair:apply', 'att:record:view', 'ai:assistant:log:view', 'ai:assistant:todo:view', 'profile:attendance:view', 'profile:payslip:view', 'report:hr:view', 'report:dept:view', 'report:attendance:view', 'report:decision:view', 'flow:transfer:view', 'sys:role:list', 'sys:user:account'],
  menus: previewMenus, dataScope: 'ALL', permissionVersion: 0, forceChangePassword: false,
}

export const useAuthStore = create<AuthState>((set) => ({
  initialized: localPreview,
  loading: false,
  ...(localPreview ? previewState : emptyState),
  initialize: async () => {
    try {
      const current = await authApi.currentUser()
      set({
        initialized: true,
        user: current,
        roles: current.roles,
        permissions: current.permissions,
        menus: current.menus,
        dataScope: current.dataScope,
        permissionVersion: current.permissionVersion,
        forceChangePassword: current.forceChangePassword,
      })
    } catch {
      tokenStorage.clear()
      set({ initialized: true, ...emptyState })
    }
  },
  login: async (request) => {
    set({ loading: true })
    try {
      const result = await authApi.login(request)
      tokenStorage.set(result.accessToken)
      set({
        user: result.userInfo,
        roles: result.roles,
        permissions: result.permissions,
        menus: result.menus,
        dataScope: result.dataScope,
        permissionVersion: result.permissionVersion,
        forceChangePassword: result.forceChangePassword,
        initialized: true,
      })
    } finally {
      set({ loading: false })
    }
  },
  logout: async () => {
    try {
      await authApi.logout()
    } finally {
      tokenStorage.clear()
      set({ initialized: true, ...emptyState })
      broadcastLogout()
    }
  },
  changePassword: async (request) => {
    await authApi.changePassword(request)
    tokenStorage.clear()
    set({ initialized: true, ...emptyState })
    broadcastLogout()
  },
  clear: () => {
    tokenStorage.clear()
    set({ initialized: true, ...emptyState })
  },
}))
