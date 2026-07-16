import { BellOutlined, LogoutOutlined, MenuFoldOutlined, MenuUnfoldOutlined, MoonOutlined, SearchOutlined, SunOutlined } from '@ant-design/icons'
import { Avatar, Badge, Button, ConfigProvider, Empty, Input, Layout, Menu, Tooltip, Typography, theme } from 'antd'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useState, useEffect, useMemo } from 'react'
import { navigationGroups, pages } from '../app/pageRegistry'
import { useThemeStore } from '../shared/utils/themeStore'
import { FloraAgent } from '../shared/components/FloraAgent'
import type { FloraState } from '../shared/components/FloraAgent'
import SidebarDecor1 from '../assets/illustrations/sidebars/sidebar-bottom-r1-c1.svg?react'
import SidebarDecor2 from '../assets/illustrations/sidebars/sidebar-bottom-r1-c2.svg?react'
import SidebarDecor3 from '../assets/illustrations/sidebars/sidebar-bottom-r1-c3.svg?react'
import sidebarDecor1Light from '../assets/illustrations/sidebars/sidebar-bottom-r1-c1.svg?url'
import sidebarDecor2Light from '../assets/illustrations/sidebars/sidebar-bottom-r1-c2.svg?url'
import sidebarDecor3Light from '../assets/illustrations/sidebars/sidebar-bottom-r1-c3.svg?url'
import { useAuthStore } from '../modules/auth/store'
import { NotificationDrawer } from '../modules/notification/components/NotificationDrawer'


const { Header, Sider, Content } = Layout

// 浅色主题配置 - iOS 极光玻璃质感
const lightTheme = {
  algorithm: theme.defaultAlgorithm,
  token: {
    colorPrimary: '#687BFF',
    colorInfo: '#687BFF',
    colorSuccess: '#65D6BE',
    colorWarning: '#F3C96B',
    colorError: '#FF9B86',
    colorBgLayout: '#F6F7FC',
    colorBgContainer: 'rgba(255, 255, 255, 0.58)', // 软玻璃容器背景
    colorBorderSecondary: 'rgba(113, 132, 166, 0.12)',
    borderRadius: 18,
    borderRadiusLG: 22,
    fontFamily: '"Outfit", "PingFang SC", "Inter", sans-serif',
    boxShadowSecondary: '0 12px 36px rgba(65, 82, 125, 0.08)',
  },
  components: {
    Layout: { headerBg: 'transparent', siderBg: 'transparent' },
    Menu: { itemSelectedBg: 'rgba(255, 255, 255, 0.62)', itemSelectedColor: '#687BFF', itemBorderRadius: 999 },
    Card: { headerFontSize: 16 },
    Button: { primaryShadow: '0 8px 18px rgba(104, 123, 255, 0.12)' },
  },
}

// 深色主题配置 - 深蓝黑石墨玻璃质感
const darkTheme = {
  algorithm: theme.darkAlgorithm,
  token: {
    colorPrimary: '#687BFF',
    colorInfo: '#687BFF',
    colorSuccess: '#65D6BE',
    colorWarning: '#F3C96B',
    colorError: '#FF9B86',
    colorBgLayout: '#081421', // 深蓝黑底色
    colorBgContainer: 'rgba(15, 31, 48, 0.62)', // 玻璃容器背景
    colorBorderSecondary: 'rgba(174, 209, 255, 0.12)',
    borderRadius: 18,
    borderRadiusLG: 22,
    fontFamily: '"Outfit", "PingFang SC", "Inter", sans-serif',
    boxShadowSecondary: '0 18px 50px rgba(0, 0, 0, 0.28)',
  },
  components: {
    Layout: { headerBg: 'transparent', siderBg: 'transparent' },
    Menu: { itemSelectedBg: 'rgba(20, 38, 60, 0.55)', itemSelectedColor: '#687BFF', itemBorderRadius: 999 },
    Card: { headerFontSize: 16 },
    Button: { primaryShadow: '0 8px 18px rgba(0, 0, 0, 0.35)' },
  },
}

// 权限匹配规则
function getPermissionBadgeText(pathname: string): string | null {
  if (pathname.startsWith('/organization')) {
    return '管理视图 / 普通员工不可见'
  }
  if (pathname.startsWith('/hr/flows')) {
    return '仅 HR 可见'
  }
  if (pathname.startsWith('/attendance')) {
    return '授权管理视图 / 普通员工不可见'
  }
  if (pathname.startsWith('/reports')) {
    return '洞察视图 / 普通员工不可见'
  }
  if (pathname.startsWith('/system')) {
    return '仅系统管理员可见'
  }
  return null
}

export function AppLayout() {
  const [collapsed, setCollapsed] = useState(false)
  const { themeMode, toggleTheme } = useThemeStore()
  const { menus, user, roles, logout } = useAuthStore()
  const [floraOpen, setFloraOpen] = useState(false)
  const [notificationOpen, setNotificationOpen] = useState(false)
  const [unreadCount, setUnreadCount] = useState(0)
  const [floraState, setFloraState] = useState<FloraState>('idle')
  const [messages, setMessages] = useState<{ sender: 'bot' | 'user'; text: string }[]>([
    { sender: 'bot', text: '你好，我是 Flora。检测到当前页面是系统配置中心。需要我帮你快捷更改角色权限、备份数据或优化通知模板吗？' }
  ])
  const [inputMsg, setInputMsg] = useState('')

  const navigate = useNavigate()
  const location = useLocation()
  const allowedPaths = useMemo(() => menus.flatMap(function flatten(menu): string[] {
    return [...(menu.path ? [menu.path] : []), ...menu.children.flatMap(flatten)]
  }), [menus])
  const permittedNavigationGroups = useMemo(() => navigationGroups
    .map((group) => ({
      ...group,
      items: group.items.filter((item) => allowedPaths.some((path) =>
        item.key === path || path.startsWith(`${item.key}/`))),
    }))
    .filter((group) => group.items.length > 0), [allowedPaths])

  useEffect(() => {
    const handleTriggerFlora = (e: Event) => {
      const customEvent = e as CustomEvent
      setFloraOpen(true)
      setFloraState('thinking')
      const text = customEvent.detail || '优化'
      setMessages(prev => [...prev, { sender: 'user', text }])
      setTimeout(() => {
        setMessages(prev => [...prev, {
          sender: 'bot',
          text: '已为您分析系统角色配置。检测到“测试审计员”、“流程复核助理”等 3 个角色近 90 天未分配给任何用户，为了安全起见，建议前往“用户与角色”模块予以停用或合并。'
        }])
        setFloraState('happy')
        setTimeout(() => setFloraState('listening'), 3000)
      }, 800)
    }

    window.addEventListener('trigger-flora', handleTriggerFlora)
    return () => {
      window.removeEventListener('trigger-flora', handleTriggerFlora)
    }
  }, [])

  useEffect(() => {
    const openNotifications = () => setNotificationOpen(true)
    window.addEventListener('open-notifications', openNotifications)
    return () => window.removeEventListener('open-notifications', openNotifications)
  }, [])
  const selectedKey = permittedNavigationGroups
    .flatMap((group) => group.items)
    .map((item) => item.key)
    .sort((a, b) => b.length - a.length)
    .find((item) => location.pathname.startsWith(item))

  const activeGroupIndex = permittedNavigationGroups.findIndex(group =>
    group.items.some(item => item.key === selectedKey)
  )

  const currentTitle = pages[location.pathname]?.title ?? (selectedKey ? pages[selectedKey]?.title : undefined) ?? 'Flowora HR'
  const permissionBadge = getPermissionBadgeText(location.pathname)

  const handleSend = () => {
    if (!inputMsg.trim()) return
    const userText = inputMsg
    setMessages(prev => [...prev, { sender: 'user', text: userText }])
    setInputMsg('')
    setFloraState('thinking')
    setTimeout(() => {
      let reply = `已收到您的反馈："${userText}"。您可以继续点击左侧导航浏览其他模块，或在系统设置里配置各项安全策略。`
      if (userText.includes('角色') || userText.includes('优化')) {
        reply = '已为您扫描出 3 个长期未分配用户的冗余角色：“考勤专员-临时”、“测试审计员”、“流程复核助理”，建议在“用户与角色”中予以停用。'
      } else if (userText.includes('备份')) {
        reply = '最近一次系统自动备份成功完成于：今日 04:30:12。备份文件安全存储于 AWS 华东可用区，处于健康加密状态。'
      }
      setMessages(prev => [...prev, { sender: 'bot', text: reply }])
      setFloraState('happy')
      setTimeout(() => setFloraState('listening'), 3000)
    }, 800)
  }

  return (
    <ConfigProvider theme={themeMode === 'light' ? lightTheme : darkTheme}>
      <div className={`flowora-app-container flowora-${themeMode}`}>
        <Layout className="app-layout-inner">
          <Sider className="app-sider" breakpoint="xl" collapsedWidth="0" collapsible collapsed={collapsed} trigger={null} width={210}>
            <div className="sider-content">
              <div className="brand">
              <span className="brand-mark"><i /><i /><i /></span>
              {!collapsed && <span className="brand-name">Flowora HR</span>}
            </div>
            <div className="nav-caption">以人为本 · 让成长更有温度</div>
            {permittedNavigationGroups.length === 0 && !collapsed && (
              <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无菜单权限" />
            )}
            {permittedNavigationGroups.map((group) => (
              <div className="nav-group" key={group.label}>
                <span>{!collapsed && group.label}</span>
                <Menu
                  theme={themeMode}
                  mode="inline"
                  selectedKeys={selectedKey ? [selectedKey] : []}
                  items={group.items.map((item) => ({
                    key: item.key,
                    label: item.label,
                    icon: item.icon,
                  }))}
                  onClick={({ key }) => navigate(key)}
                />
              </div>
            ))}
            {!collapsed && (
              <div className="sidebar-footer-decor">
                {themeMode === 'light' ? (
                  <img
                    src={activeGroupIndex === 0 ? sidebarDecor1Light : activeGroupIndex === 1 ? sidebarDecor2Light : sidebarDecor3Light}
                    alt=""
                  />
                ) : activeGroupIndex === 0 ? <SidebarDecor1 /> :
                  activeGroupIndex === 1 ? <SidebarDecor2 /> :
                  <SidebarDecor3 />}
              </div>
            )}
            </div>
          </Sider>
          <Layout className="app-main-layout">
            <Header className="topbar">
              <Button className="collapse-button" type="text" icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />} onClick={() => setCollapsed(!collapsed)} />
              <Typography.Title level={3} className="topbar-title">
                {currentTitle}
                {permissionBadge && <span className="permission-badge">{permissionBadge}</span>}
              </Typography.Title>
              <Input className="global-search" prefix={<SearchOutlined />} placeholder="搜索成员、文档或功能" allowClear />
              <div className="topbar-actions">
                <Button
                  type="text"
                  shape="circle"
                  icon={themeMode === 'light' ? <MoonOutlined /> : <SunOutlined />}
                  onClick={toggleTheme}
                  title={themeMode === 'light' ? '切换到深色模式' : '切换到浅色模式'}
                  className="theme-toggle-btn"
                />
                <Tooltip title="通知中心">
                  <Badge count={unreadCount} size="small" overflowCount={99}>
                    <Button type="text" shape="circle" icon={<BellOutlined />} aria-label="打开通知中心" onClick={() => setNotificationOpen(true)} />
                  </Badge>
                </Tooltip>
                <Avatar className="user-avatar">{user?.realName?.slice(0, 1) ?? '用'}</Avatar>
                <div className="user-meta"><strong>{user?.realName ?? user?.employeeNo}</strong><span>{roles.join(' / ')}</span></div>
                <Tooltip title="退出登录">
                  <Button
                    type="text"
                    shape="circle"
                    icon={<LogoutOutlined />}
                    aria-label="退出登录"
                    onClick={async () => {
                      await logout()
                      navigate('/login', { replace: true })
                    }}
                  />
                </Tooltip>
              </div>
            </Header>
            <Content className="page-content">
              <Outlet />
            </Content>
          </Layout>
        </Layout>

        <NotificationDrawer open={notificationOpen} onClose={() => setNotificationOpen(false)} onUnreadCountChange={setUnreadCount} />

        {/* 全局固定 AI 助手 (Flora) */}
        <div 
          className={`global-flora-agent ${floraOpen ? 'active' : ''}`}
          onClick={() => {
            const nextOpen = !floraOpen
            setFloraOpen(nextOpen)
            setFloraState(nextOpen ? 'listening' : 'idle')
          }}
          title="Flora 智能助手"
        >
          <FloraAgent state={floraOpen && floraState === 'idle' ? 'listening' : floraState} size={64} />
          <div className="flora-hover-bubble">
            需要我帮你配置系统吗？
          </div>
        </div>

        {/* AI 对话面板 */}
        <div className={`flora-sliding-panel ${floraOpen ? 'open' : ''}`}>
          <div className="flora-panel-header">
            <div className="flora-panel-title">
              <FloraAgent state={floraOpen && floraState === 'idle' ? 'listening' : floraState} size={28} />
              <h3>Flora 智能助手</h3>
            </div>
            <Button 
              type="text" 
              icon={<MenuFoldOutlined style={{ transform: 'rotate(180deg)' }} />} 
              onClick={() => {
                setFloraOpen(false)
                setFloraState('idle')
              }} 
            />
          </div>

          <div className="flora-panel-body">
            {messages.map((m, idx) => (
              <div 
                key={idx} 
                className={`flora-msg-bubble ${m.sender}`}
              >
                {m.text}
              </div>
            ))}
          </div>
          <div className="flora-panel-footer">
            <div style={{ display: 'flex', gap: 8 }}>
              <Input 
                value={inputMsg}
                onChange={e => setInputMsg(e.target.value)}
                onPressEnter={handleSend}
                placeholder="给 Flora 发送消息..."
                style={{ flex: 1, borderRadius: 8 }}
              />
              <Button type="primary" onClick={handleSend} style={{ borderRadius: 8 }}>发送</Button>
            </div>
          </div>
        </div>
      </div>
    </ConfigProvider>
  )
}
