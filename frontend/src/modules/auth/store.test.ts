import { beforeEach, describe, expect, it, vi } from 'vitest'
import { tokenStorage } from '../../shared/auth/tokenStorage'
import type { AuthUser, ChangePasswordRequest } from './types'

const { broadcastLogoutMock, changePasswordMock } = vi.hoisted(() => ({
  broadcastLogoutMock: vi.fn(),
  changePasswordMock: vi.fn(),
}))

vi.mock('./api', () => ({
  authApi: {
    changePassword: changePasswordMock,
  },
}))

vi.mock('../../shared/auth/sessionEvents', () => ({
  broadcastLogout: broadcastLogoutMock,
}))

import { useAuthStore } from './store'

const user: AuthUser = {
  userId: '1',
  employeeId: '10',
  employeeNo: 'E001',
  realName: '测试用户',
  tokenVersion: 1,
}

const request: ChangePasswordRequest = {
  currentPassword: 'Current123',
  newPassword: 'Changed123',
  confirmPassword: 'Changed123',
}

describe('auth store changePassword', () => {
  beforeEach(() => {
    changePasswordMock.mockReset()
    broadcastLogoutMock.mockReset()
    tokenStorage.set('active-access-token')
    useAuthStore.setState({
      initialized: true,
      user,
      roles: ['employee'],
      permissions: ['profile:read'],
      menus: [],
      dataScope: 'SELF',
      permissionVersion: 1,
      forceChangePassword: true,
    })
  })

  it('keeps the current session when password change fails', async () => {
    changePasswordMock.mockRejectedValueOnce(new Error('当前密码错误'))

    await expect(useAuthStore.getState().changePassword(request)).rejects.toThrow('当前密码错误')

    expect(tokenStorage.get()).toBe('active-access-token')
    expect(useAuthStore.getState().user).toEqual(user)
    expect(useAuthStore.getState().forceChangePassword).toBe(true)
    expect(broadcastLogoutMock).not.toHaveBeenCalled()
  })

  it('clears the session after password change succeeds', async () => {
    changePasswordMock.mockResolvedValueOnce(undefined)

    await useAuthStore.getState().changePassword(request)

    expect(tokenStorage.get()).toBeNull()
    expect(useAuthStore.getState().user).toBeNull()
    expect(useAuthStore.getState().forceChangePassword).toBe(false)
    expect(broadcastLogoutMock).toHaveBeenCalledOnce()
  })
})
