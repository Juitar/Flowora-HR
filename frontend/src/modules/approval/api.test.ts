import { beforeEach, describe, expect, it, vi } from 'vitest'

const { getMock, postMock, randomUUIDMock } = vi.hoisted(() => ({
  getMock: vi.fn(),
  postMock: vi.fn(),
  randomUUIDMock: vi.fn(),
}))

vi.mock('../../shared/http/client', () => ({
  httpClient: { get: getMock, post: postMock },
}))

import { approvalApi } from './api'

describe('approval api', () => {
  beforeEach(() => {
    getMock.mockReset()
    postMock.mockReset()
    randomUUIDMock.mockReset()
    randomUUIDMock
      .mockReturnValueOnce('request-uuid-1')
      .mockReturnValueOnce('request-uuid-2')
      .mockReturnValueOnce('request-uuid-3')
    vi.stubGlobal('crypto', { randomUUID: randomUUIDMock })
    postMock.mockResolvedValue({ data: { code: 0, message: 'ok', data: {} } })
    getMock.mockResolvedValue({ data: { code: 0, message: 'ok', data: { records: [] } } })
  })

  it('sends server-side filters and paging for pending tasks', async () => {
    await approvalApi.pending(2, 20, {
      processType: 'ATTENDANCE_REPAIR', keyword: 'E001',
      dateFrom: '2026-07-01', dateTo: '2026-07-16',
    })

    expect(getMock).toHaveBeenCalledWith('/process/tasks/my-pending', {
      params: { page: 2, pageSize: 20, processType: 'ATTENDANCE_REPAIR', keyword: 'E001',
        dateFrom: '2026-07-01', dateTo: '2026-07-16' },
    })
  })

  it('includes optimistic version and a unique request id in approval writes', async () => {
    await approvalApi.approve('task-1', 7, '同意')
    await approvalApi.reject('task-2', 3, '资料不完整')
    await approvalApi.cancel('instance-1', 4, '撤回修改')

    expect(postMock).toHaveBeenNthCalledWith(1, '/process/tasks/task-1/approve', {
      version: 7, comment: '同意', requestId: 'request-uuid-1',
    })
    expect(postMock).toHaveBeenNthCalledWith(2, '/process/tasks/task-2/reject', {
      version: 3, comment: '资料不完整', requestId: 'request-uuid-2',
    })
    expect(postMock).toHaveBeenNthCalledWith(3, '/process/instances/instance-1/cancel', {
      version: 4, reason: '撤回修改', requestId: 'request-uuid-3',
    })
    expect(randomUUIDMock).toHaveBeenCalledTimes(3)
  })

  it('uses a request id for urge commands', async () => {
    await approvalApi.urge('task-3', '请及时处理')

    expect(postMock).toHaveBeenCalledWith('/process/tasks/task-3/urge', {
      comment: '请及时处理', requestId: 'request-uuid-1',
    })
  })
})
