import { httpClient } from '../../shared/http/client'
import type { Result } from '../../shared/types/api'
import type { NotificationMessage } from './types'

export const notificationApi = {
  async list(): Promise<NotificationMessage[]> {
    const response = await httpClient.get<Result<NotificationMessage[]>>('/notifications/messages')
    return response.data.data
  },
  async unreadCount(): Promise<number> {
    const response = await httpClient.get<Result<number>>('/notifications/messages/unread-count')
    return response.data.data
  },
  async markRead(id: string): Promise<void> {
    await httpClient.post<Result<null>>(`/notifications/messages/${id}/read`)
  },
  async markAllRead(): Promise<void> {
    await httpClient.post<Result<null>>('/notifications/messages/read-all')
  },
}
