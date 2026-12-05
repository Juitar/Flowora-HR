import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import type { Result } from '../types/api'
import { tokenStorage } from '../auth/tokenStorage'

const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api'

export class ApiBusinessError extends Error {
  constructor(public readonly code: number, message: string) {
    super(message)
    this.name = 'ApiBusinessError'
  }
}

export const httpClient = axios.create({
  baseURL,
  timeout: 15_000,
  withCredentials: true,
})

if (import.meta.env.DEV && import.meta.env.MODE === 'demo') {
  httpClient.defaults.adapter = async (config) => (await import('./previewAdapter')).previewAdapter(config)
}

export class ApiError extends Error {
  constructor(message: string, public readonly status?: number, public readonly data?: unknown) {
    super(message)
    this.name = 'ApiError'
  }
}

export function isConflictError(error: unknown): boolean {
  return (error instanceof ApiError && error.status === 409)
    || (error instanceof ApiBusinessError && error.code === 2_09_001)
}

const refreshClient = axios.create({
  baseURL,
  timeout: 15_000,
  withCredentials: true,
})

httpClient.interceptors.request.use((config) => {
  const token = tokenStorage.get()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

let redirectingToLogin = false
let refreshPromise: Promise<string> | null = null

type RetryableConfig = InternalAxiosRequestConfig & { _retry?: boolean }

function refreshAccessToken(): Promise<string> {
  if (!refreshPromise) {
    refreshPromise = refreshClient.post<Result<{ accessToken: string }>>('/auth/token/refresh')
      .then((response) => {
        if (response.data.code !== 0 || !response.data.data?.accessToken) {
          throw new Error(response.data.message || '登录状态已失效')
        }
        tokenStorage.set(response.data.data.accessToken)
        return response.data.data.accessToken
      })
      .finally(() => {
        refreshPromise = null
      })
  }
  return refreshPromise
}

function redirectToLogin(): void {
  if (redirectingToLogin) return
  redirectingToLogin = true
  tokenStorage.clear()
  const redirect = `${window.location.pathname}${window.location.search}`
  if (window.location.pathname !== '/login') {
    window.location.assign(`/login?redirect=${encodeURIComponent(redirect)}`)
  } else {
    redirectingToLogin = false
  }
}

httpClient.interceptors.response.use((response) => {
  const result = response.data as Result<unknown>
  if (result.code !== 0) return Promise.reject(new ApiBusinessError(result.code, result.message))
  return response
}, async (error: AxiosError<Result<unknown>>) => {
  const config = error.config as RetryableConfig | undefined
  const url = config?.url ?? ''
  const mayRefresh = error.response?.status === 401
    && config
    && !config._retry
    && !url.includes('/auth/login')
    && !url.includes('/auth/token/refresh')

  if (mayRefresh) {
    config._retry = true
    try {
      const token = await refreshAccessToken()
      config.headers.Authorization = `Bearer ${token}`
      return await httpClient.request(config)
    } catch {
      redirectToLogin()
    }
  } else if (error.response?.status === 401 && !url.includes('/auth/login')) {
    redirectToLogin()
  }

  const result = error.response?.data
  return Promise.reject(new ApiError(result?.message || error.message || '网络请求失败',
    error.response?.status, result?.data))
})
