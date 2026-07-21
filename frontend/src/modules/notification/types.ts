export type NotificationPriority = 'LOW' | 'NORMAL' | 'HIGH'
export type NotificationReadStatus = 'UNREAD' | 'READ'

export type NotificationMessage = {
  id: string
  businessType: string
  businessId?: string | number | null
  templateCode?: string | null
  title: string
  content: string
  linkUrl?: string | null
  priority: NotificationPriority | string
  readStatus: NotificationReadStatus
  readTime?: string | null
}
