import { beforeEach, describe, expect, it, vi } from 'vitest'

const { getMock, postMock, randomUUIDMock } = vi.hoisted(() => ({
  getMock: vi.fn(),
  postMock: vi.fn(),
  randomUUIDMock: vi.fn(),
}))

vi.mock('../../shared/http/client', () => ({
  httpClient: { get: getMock, post: postMock },
}))

import { profileApi } from './api'

describe('profile payslip api', () => {
  beforeEach(() => {
    getMock.mockReset()
    postMock.mockReset()
    randomUUIDMock.mockReset()
    randomUUIDMock.mockReturnValue('request-uuid-1')
    vi.stubGlobal('crypto', { randomUUID: randomUUIDMock })
    postMock.mockResolvedValue({ data: { code: 0, message: 'ok', data: { ticket: 'ticket-1' } } })
    getMock.mockResolvedValue({ data: { code: 0, message: 'ok', data: {} } })
  })

  it('preserves a large payslip id for second-factor verification and the detail path', async () => {
    const payslipId = '2078487206035177473'

    await profileApi.secondFactor(payslipId, 'password')
    await profileApi.payslip(payslipId, 'ticket-1')

    expect(postMock).toHaveBeenCalledWith('/auth/second-factor', expect.objectContaining({ businessId: payslipId }))
    expect(getMock).toHaveBeenCalledWith(`/profile/me/payslips/${payslipId}`, {
      headers: { 'X-Second-Factor-Ticket': 'ticket-1' },
    })
  })
})
