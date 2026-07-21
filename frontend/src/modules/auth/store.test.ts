import { beforeEach, describe, expect, it, vi } from 'vitest'
import { tokenStorage } from '../../shared/auth/tokenStorage'
import type { AuthUser, ChangePasswordRequest } from './types'

const { broadcastLogoutMock, changePasswordMock, currentUserMock, loginMock, logoutMock } = vi.hoisted(() => ({
  broadcastLogoutMock: vi.fn(),
  changePasswordMock: vi.fn(),
  currentUserMock: vi.fn(),
  loginMock: vi.fn(),
  logoutMock: vi.fn(),
}))

vi.mock('./api', () => ({
  authApi: {
    changePassword: changePasswordMock,
    currentUser: currentUserMock,
    login: loginMock,
    logout: logoutMock,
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
    currentUserMock.mockReset()
    loginMock.mockReset()
    logoutMock.mockReset()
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

  it('keeps access token in memory and stores the server permission context after login', async () => {
    loginMock.mockResolvedValueOnce({
      accessToken: 'new-access-token', expiresIn: 7200, forceChangePassword: false, userInfo: user,
      roles: ['HR_SPECIALIST'], permissions: ['process:instance:view'], dataScope: 'ALL',
      permissionVersion: 3, menus: [],
    })

    await useAuthStore.getState().login({
      employeeNo: 'E001', password: 'Secret123', captchaKey: 'captcha-key', captchaCode: '1234',
    })

    expect(tokenStorage.get()).toBe('new-access-token')
    expect(useAuthStore.getState()).toMatchObject({
      user, roles: ['HR_SPECIALIST'], permissions: ['process:instance:view'],
      dataScope: 'ALL', permissionVersion: 3, initialized: true,
    })
  })

  it('restores the permission context from current-user', async () => {
    tokenStorage.clear()
    useAuthStore.setState({ initialized: false, user: null })
    currentUserMock.mockResolvedValueOnce({
      ...user, forceChangePassword: false, roles: ['EMPLOYEE'], permissions: ['profile:view'],
      menus: [], dataScope: 'SELF', permissionVersion: 2,
    })

    await useAuthStore.getState().initialize()

    expect(useAuthStore.getState()).toMatchObject({
      initialized: true, user, roles: ['EMPLOYEE'], permissions: ['profile:view'],
      dataScope: 'SELF', permissionVersion: 2,
    })
  })

  it('fails closed when session restoration fails', async () => {
    currentUserMock.mockRejectedValueOnce(new Error('unauthorized'))
    useAuthStore.setState({ initialized: false })

    await useAuthStore.getState().initialize()

    expect(tokenStorage.get()).toBeNull()
    expect(useAuthStore.getState()).toMatchObject({
      initialized: true, user: null, roles: [], permissions: [], menus: [], dataScope: null,
    })
  })
})
