import axios from 'axios'
import type { Result } from '../types/api'

export class ApiBusinessError extends Error {
  constructor(public readonly code: number, message: string) {
    super(message)
    this.name = 'ApiBusinessError'
  }
}

export const httpClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
  timeout: 15_000,
})

httpClient.interceptors.response.use((response) => {
  const result = response.data as Result<unknown>
  if (result.code !== 0) return Promise.reject(new ApiBusinessError(result.code, result.message))
  return response
})
