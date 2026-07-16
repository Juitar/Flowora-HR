import { httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'
import type { AttendanceData, EditableProfile, LoginLog, Payslip, PayslipDetail, Preference, ProfileData } from './types'

export const profileApi = {
  async dashboard(): Promise<Record<string, unknown>> {
    const response = await httpClient.get<Result<Record<string, unknown>>>('/profile/me/dashboard')
    return response.data.data
  },
  async me(): Promise<ProfileData> {
    const response = await httpClient.get<Result<ProfileData>>('/profile/me')
    return response.data.data
  },
  async updateEditableInfo(values: EditableProfile, version: number): Promise<void> {
    await httpClient.put<Result<null>>('/profile/me/editable-info', values, { params: { version } })
  },
  async attendance(month: string): Promise<AttendanceData> {
    const response = await httpClient.get<Result<AttendanceData>>('/profile/me/attendance', { params: { month } })
    return response.data.data
  },
  async payslips(year: number): Promise<Payslip[]> {
    const response = await httpClient.get<Result<Payslip[]>>('/profile/me/payslips', { params: { year } })
    return response.data.data
  },
  async secondFactor(payslipId: string, password: string): Promise<string> {
    const response = await httpClient.post<Result<{ ticket: string }>>('/auth/second-factor', {
      purpose: 'PAYSLIP_VIEW',
      businessId: payslipId,
      password,
      requestId: crypto.randomUUID(),
    })
    return response.data.data.ticket
  },
  async payslip(id: string, ticket: string): Promise<PayslipDetail> {
    const response = await httpClient.get<Result<PayslipDetail>>(`/profile/me/payslips/${id}`, {
      headers: { 'X-Second-Factor-Ticket': ticket },
    })
    return response.data.data
  },
  async loginLogs(): Promise<LoginLog[]> {
    const response = await httpClient.get<Result<LoginLog[]>>('/profile/me/security/login-logs')
    return response.data.data
  },
  async updatePreferences(values: Preference): Promise<Preference> {
    const response = await httpClient.put<Result<Preference>>('/profile/me/preferences', values)
    return response.data.data
  },
}
