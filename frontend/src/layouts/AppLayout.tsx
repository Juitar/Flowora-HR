import { ArrowRightOutlined, BellOutlined, LogoutOutlined, MenuFoldOutlined, MenuUnfoldOutlined, MoonOutlined, SunOutlined } from '@ant-design/icons'
import { Avatar, Badge, Button, ConfigProvider, Layout, Menu, Tooltip, Typography, theme } from 'antd'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useState, useEffect, useMemo, useRef } from 'react'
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
import { profileApi } from '../modules/profile/api'
import { NotificationDrawer } from '../modules/notification/components/NotificationDrawer'
import { useNotifications } from '../modules/notification/hooks/useNotifications'
import { AssistantPanel } from '../modules/ai/components/AssistantPanel'
import { aiApi, type AiPageSuggestion, type AiTodos } from '../modules/ai/api'
import { resetAiAssistantState, useAiAssistantStore } from '../modules/ai/store'
import { AppErrorBoundary } from '../shared/components/AppErrorBoundary'
import { FloworaEmptyState, renderFloworaEmpty } from '../shared/components/FloworaEmptyState'
import { GlobalSearch, type GlobalSearchRoute } from '../shared/components/GlobalSearch'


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

export function AppLayout() {
  const [collapsed, setCollapsed] = useState(false)
  const { themeMode, toggleTheme } = useThemeStore()
  const { menus, user, roles, permissions, logout } = useAuthStore()
  const floraOpen = useAiAssistantStore((state) => state.panelOpen)
  const openFloraPanel = useAiAssistantStore((state) => state.openPanel)
  const closeFloraPanel = useAiAssistantStore((state) => state.closePanel)
  const [notificationOpen, setNotificationOpen] = useState(false)
  const notifications = useNotifications(true)
  const [floraState, setFloraState] = useState<FloraState>('idle')
  const [floraTodos, setFloraTodos] = useState<AiTodos | null>(null)
  const [floraPageHint, setFloraPageHint] = useState<AiPageSuggestion | null>(null)
  const [profileName, setProfileName] = useState<string | null>(null)
  const [floraPosition, setFloraPosition] = useState<{ left: number; top: number } | null>(null)
  const floraDrag = useRef<{ startX: number; startY: number; left: number; top: number; moved: boolean } | null>(null)
  const floraContextVersion = useRef(0)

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
    const handleTriggerFlora = () => {
      openFloraPanel()
      setFloraState('listening')
    }

    window.addEventListener('trigger-flora', handleTriggerFlora)
    return () => {
      window.removeEventListener('trigger-flora', handleTriggerFlora)
    }
  }, [openFloraPanel])

  useEffect(() => () => resetAiAssistantState(), [])

  useEffect(() => {
    if (!user) return
    let active = true
    const loadTodos = () => { void aiApi.todos().then((value) => { if (active) setFloraTodos(value) }).catch(() => { if (active) setFloraTodos(null) }) }
    loadTodos()
    const timer = window.setInterval(loadTodos, 60_000)
    return () => { active = false; window.clearInterval(timer) }
  }, [user])

  useEffect(() => {
    if (!user) { setProfileName(null); return }
    let active = true
    void profileApi.me().then((profile) => {
      const name = profile.personalInfo?.name?.trim()
      if (active) setProfileName(name || null)
    }).catch(() => { if (active) setProfileName(null) })
    return () => { active = false }
  }, [user])

  useEffect(() => {
    if (!user) return
    const contextVersion = floraContextVersion.current + 1
    floraContextVersion.current = contextVersion
    let active = true
    setFloraPageHint(null)
    void aiApi.pageSuggestions({ route: location.pathname, module: floraModule(location.pathname), contextVersion })
      .then((value) => {
        if (active && value.contextVersion === contextVersion) setFloraPageHint(value.suggestions[0] ?? null)
      })
      .catch(() => { if (active) setFloraPageHint(null) })
    return () => { active = false }
  }, [location.pathname, user])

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

  const approvalTabKey = location.pathname === '/approvals'
    ? `/approvals?tab=${new URLSearchParams(location.search).get('tab')
      ?? (permissions.includes('process:task:approve') || permissions.includes('process:task:reject') ? 'pending' : 'mine')}`
    : undefined

  const activeGroupIndex = permittedNavigationGroups.findIndex(group =>
    group.items.some(item => item.key === selectedKey)
  )

  const currentTitle = pages[location.pathname]?.title ?? (selectedKey ? pages[selectedKey]?.title : undefined) ?? 'Flowora HR'
  const globalSearchRoutes = useMemo<GlobalSearchRoute[]>(() => permittedNavigationGroups
    .flatMap((group) => group.items)
    .map((item) => ({ path: item.key, label: item.label, description: pages[item.key]?.description }))
    .filter((item, index, values) => values.findIndex((value) => value.path === item.path) === index), [permittedNavigationGroups])
  const floraTodoCount = floraTodos?.total ?? floraTodos?.items?.length ?? 0
  const firstFloraTodo = floraTodos?.items?.find((item) => isInternalRoute(item.route))
  const openFlora = () => { openFloraPanel(); setFloraState('listening') }
  const onFloraPointerDown = (event: React.PointerEvent<HTMLDivElement>) => {
    const rect = event.currentTarget.getBoundingClientRect()
    floraDrag.current = { startX: event.clientX, startY: event.clientY, left: rect.left, top: rect.top, moved: false }
    event.currentTarget.setPointerCapture(event.pointerId)
  }
  const onFloraPointerMove = (event: React.PointerEvent<HTMLDivElement>) => {
    const drag = floraDrag.current
    if (!drag) return
    const deltaX = event.clientX - drag.startX
    const deltaY = event.clientY - drag.startY
    if (Math.abs(deltaX) + Math.abs(deltaY) > 4) drag.moved = true
    const left = Math.min(Math.max(8, drag.left + deltaX), Math.max(8, window.innerWidth - 84))
    const top = Math.min(Math.max(8, drag.top + deltaY), Math.max(8, window.innerHeight - 92))
    setFloraPosition({ left, top })
  }
  const onFloraPointerUp = (event: React.PointerEvent<HTMLDivElement>) => {
    if (event.currentTarget.hasPointerCapture(event.pointerId)) event.currentTarget.releasePointerCapture(event.pointerId)
  }
  const onFloraClick = () => {
    const moved = floraDrag.current?.moved
    floraDrag.current = null
    if (!moved) openFlora()
  }
  const openFloraTodo = (route?: string) => {
    if (route && isInternalRoute(route)) navigate(route)
    else openFlora()
  }

  return (
    <ConfigProvider theme={themeMode === 'light' ? lightTheme : darkTheme} renderEmpty={renderFloworaEmpty}>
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
              <FloworaEmptyState title="暂无菜单权限" description="当前账号没有可访问的菜单。" />
            )}
            {permittedNavigationGroups.map((group) => (
              <div className="nav-group" key={group.label}>
                <span>{!collapsed && group.label}</span>
                <Menu
                  theme={themeMode}
                  mode="inline"
                  selectedKeys={approvalTabKey ? [approvalTabKey] : selectedKey ? [selectedKey] : []}
                  defaultOpenKeys={['/approvals']}
                  items={group.items.map((item) => ({
                    key: item.key,
                    label: item.label,
                    icon: item.icon,
                    ...(item.key === '/approvals' ? { children: [
                      ...((permissions.includes('process:task:approve') || permissions.includes('process:task:reject'))
                        ? [{ key: '/approvals?tab=pending', label: '我的待办' }] : []),
                      { key: '/approvals?tab=mine', label: '我的申请' },
                    ] } : {}),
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
              <Typography.Title level={3} className="topbar-title">{currentTitle}</Typography.Title>
              <GlobalSearch routes={globalSearchRoutes} />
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
                  <Badge count={notifications.unreadCount} size="small" overflowCount={99}>
                    <Button type="text" shape="circle" icon={<BellOutlined />} aria-label="打开通知中心" onClick={() => setNotificationOpen(true)} />
                  </Badge>
                </Tooltip>
                <Avatar className="user-avatar">{(profileName ?? user?.realName ?? user?.employeeNo ?? '用').slice(0, 1)}</Avatar>
                <div className="user-meta"><strong>{profileName ?? user?.realName ?? user?.employeeNo}</strong><span>{roles.join(' / ')}</span></div>
                <Tooltip title="退出登录">
                  <Button
                    type="text"
                    shape="circle"
                    icon={<LogoutOutlined />}
                    aria-label="退出登录"
                    onClick={async () => {
                      resetAiAssistantState()
                      await logout()
                      navigate('/login', { replace: true })
                    }}
                  />
                </Tooltip>
              </div>
            </Header>
            <Content className="page-content">
              {import.meta.env.DEV && import.meta.env.MODE === 'demo' && <div role="status" style={{ padding: '8px 16px', marginBottom: 12, borderRadius: 8, background: '#fff7e6', color: '#874d00' }}>本地预览 · 页面数据为模拟数据，业务操作不会提交</div>}
              <AppErrorBoundary scope="page"><Outlet /></AppErrorBoundary>
            </Content>
          </Layout>
        </Layout>

        <NotificationDrawer open={notificationOpen} onClose={() => setNotificationOpen(false)} notifications={notifications} />

        {/* 全局固定 AI 助手 (Flora) */}
        {!floraOpen && <div
          className={`global-flora-agent ${floraOpen ? 'active' : ''} ${floraDrag.current ? 'is-dragging' : ''}`}
          style={floraPosition ? { left: floraPosition.left, top: floraPosition.top, right: 'auto', bottom: 'auto' } : undefined}
          role="button"
          tabIndex={0}
          aria-label={floraTodoCount > 0 ? `打开 Flora 智能助手，当前有 ${floraTodoCount} 项待办` : '打开 Flora 智能助手'}
          onPointerDown={onFloraPointerDown}
          onPointerMove={onFloraPointerMove}
          onPointerUp={onFloraPointerUp}
          onClick={onFloraClick}
          onKeyDown={(event) => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); openFlora() } }}
          title="Flora 智能助手"
        >
          <FloraAgent state={floraOpen && floraState === 'idle' ? 'listening' : floraState} size={64} />
          {floraPageHint || floraTodoCount > 0 ? <div className={`flora-context-bubble ${floraTodoCount > 0 ? 'has-todos' : ''} ${floraPosition && floraPosition.left < 268 ? 'align-start' : ''}`} onPointerDown={(event) => event.stopPropagation()} onClick={(event) => event.stopPropagation()}>
            {floraPageHint && <Button className="flora-page-hint" type="text" size="small" onClick={openFlora}>{floraPageHint.text}</Button>}
            {floraTodoCount > 0 && <div className="flora-todo-bubble">
              <span><strong>{floraTodoCount}</strong> 项待办</span>
              {firstFloraTodo && <Button type="link" size="small" icon={<ArrowRightOutlined />} onClick={() => openFloraTodo(firstFloraTodo.route)}>去处理</Button>}
            </div>}
          </div> : <div className="flora-hover-bubble">需要我帮你处理工作吗？</div>}
        </div>}

        <AssistantPanel open={floraOpen} onClose={() => { closeFloraPanel(); setFloraState('idle') }} onStateChange={setFloraState} />
      </div>
    </ConfigProvider>
  )
}

function isInternalRoute(route?: string): route is string {
  return Boolean(route && route.startsWith('/') && !route.startsWith('//'))
}

function floraModule(route: string): string {
  if (route.startsWith('/me/attendance') || route.startsWith('/attendance')) return 'attendance'
  return route.split('/')[1] || 'dashboard'
}
