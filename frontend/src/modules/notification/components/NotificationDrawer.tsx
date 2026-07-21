import { ExclamationCircleOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, Button, Drawer, List, Modal, Space, Spin, Tag, Typography, message } from 'antd'
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import type { NotificationMessage } from '../types'
import { useNotifications } from '../hooks/useNotifications'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'

type NotificationDrawerProps = {
  open: boolean
  onClose: () => void
  notifications: ReturnType<typeof useNotifications>
}

export function NotificationDrawer({ open, onClose, notifications }: NotificationDrawerProps) {
  const navigate = useNavigate()
  const [selected, setSelected] = useState<NotificationMessage | null>(null)
  const [markingAll, setMarkingAll] = useState(false)

  useEffect(() => {
    if (open) void notifications.reload()
  }, [open, notifications.reload])

  const openMessage = async (item: NotificationMessage) => {
    let markedRead = item.readStatus === 'READ'
    if (item.readStatus === 'UNREAD') {
      try {
        markedRead = await notifications.markRead(item)
      } catch {
        message.warning('已读状态同步失败，不影响查看消息')
      }
    }
    setSelected(markedRead ? { ...item, readStatus: 'READ' } : item)
  }

  const markAllRead = async () => {
    setMarkingAll(true)
    try {
      await notifications.markAllRead()
      message.success('全部通知已标记为已读')
    } catch (error) {
      message.error(error instanceof Error ? error.message : '全部已读操作失败')
    } finally {
      setMarkingAll(false)
    }
  }

  return <>
    <Drawer
      title="通知中心"
      open={open}
      onClose={onClose}
      width="min(460px, 100vw)"
      destroyOnHidden
      extra={<Space><Button type="link" icon={<ReloadOutlined />} onClick={() => void notifications.reload()}>刷新</Button><Button type="link" disabled={!notifications.unreadCount} loading={markingAll} onClick={() => void markAllRead()}>全部已读</Button></Space>}
    >
      {notifications.error && <Alert type="error" showIcon message="通知加载失败" description={notifications.error} action={<Button size="small" onClick={() => void notifications.reload()}>重试</Button>} />}
      {notifications.loading ? <div className="notification-loading"><Spin /></div> : !notifications.error && notifications.messages.length === 0 ? <FloworaEmptyState title="暂无通知" /> : <List
        className="notification-list"
        dataSource={notifications.messages}
        renderItem={(item) => <List.Item className={item.readStatus === 'UNREAD' ? 'notification-unread' : undefined} onClick={() => void openMessage(item)}>
          <List.Item.Meta
            title={<Space size={8}><Typography.Text strong={item.readStatus === 'UNREAD'}>{item.title}</Typography.Text>{item.priority === 'HIGH' && <Tag color="error">重要</Tag>}</Space>}
            description={<Typography.Paragraph ellipsis={{ rows: 2 }} className="notification-summary">{item.content}</Typography.Paragraph>}
          />
          {item.readStatus === 'UNREAD' && <span className="notification-unread-dot" aria-label="未读" />}
        </List.Item>}
      />}
    </Drawer>
    <Modal title={selected?.title} open={Boolean(selected)} footer={null} onCancel={() => setSelected(null)}>
      {selected && <Space direction="vertical" size={16} className="notification-detail">
        <Space><Tag color={selected.priority === 'HIGH' ? 'error' : 'default'}>{selected.priority === 'HIGH' ? '重要通知' : '通知'}</Tag><Typography.Text type="secondary">{selected.readStatus === 'READ' ? '已读' : '未读'}</Typography.Text></Space>
        <Typography.Paragraph>{selected.content}</Typography.Paragraph>
        {selected.linkUrl && resolveInternalTarget(selected.linkUrl) && <Alert showIcon type="info" icon={<ExclamationCircleOutlined />} message="关联业务入口" description="目标页面会继续执行路由和后端权限校验。" action={<Button size="small" onClick={() => { const target = resolveInternalTarget(selected.linkUrl); if (target) { setSelected(null); onClose(); navigate(target) } }}>前往查看</Button>} />}
      </Space>}
    </Modal>
  </>
}

function resolveInternalTarget(linkUrl?: string | null): string | null {
  if (!linkUrl) return null
  try {
    const target = new URL(linkUrl, window.location.origin)
    return target.origin === window.location.origin && target.pathname.startsWith('/')
      ? `${target.pathname}${target.search}${target.hash}`
      : null
  } catch {
    return null
  }
}
