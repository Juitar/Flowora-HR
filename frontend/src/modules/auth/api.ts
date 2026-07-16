import { httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'
import type { Captcha, ChangePasswordRequest, CurrentUserResponse, LoginRequest, LoginResponse } from './types'

export const authApi = {
  async captcha(): Promise<Captcha> {
    const response = await httpClient.get<Result<Captcha>>('/auth/captcha')
    return response.data.data
  },
  async login(request: LoginRequest): Promise<LoginResponse> {
    const response = await httpClient.post<Result<LoginResponse>>('/auth/login', request)
    return response.data.data
  },
  async currentUser(): Promise<CurrentUserResponse> {
    const response = await httpClient.get<Result<CurrentUserResponse>>('/auth/current-user')
    return response.data.data
  },
  async logout(): Promise<void> {
    await httpClient.post<Result<null>>('/auth/logout')
  },
  async changePassword(request: ChangePasswordRequest): Promise<void> {
    await httpClient.put<Result<null>>('/auth/password', request)
  },
}
