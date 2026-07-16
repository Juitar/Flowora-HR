import { create } from 'zustand'
import { authApi } from './api'
import { tokenStorage } from '../../shared/auth/tokenStorage'
import { broadcastLogout } from '../../shared/auth/sessionEvents'
import type { AuthUser, ChangePasswordRequest, LoginRequest, PermissionMenu } from './types'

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

export const useAuthStore = create<AuthState>((set) => ({
  initialized: false,
  loading: false,
  ...emptyState,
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
    try { await authApi.changePassword(request) }
    finally { tokenStorage.clear(); set({ initialized: true, ...emptyState }); broadcastLogout() }
  },
  clear: () => {
    tokenStorage.clear()
    set({ initialized: true, ...emptyState })
  },
}))
