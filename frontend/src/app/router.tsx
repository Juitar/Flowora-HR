import { lazy, type ReactNode, Suspense } from 'react'
import { Navigate, Route, Routes, useLocation, useParams } from 'react-router-dom'
import { Spin } from 'antd'
import { AppLayout } from '../layouts/AppLayout'
import { dynamicPages, pages } from './pageRegistry'
import { ScaffoldPage } from '../shared/components/ScaffoldPage'
import { AuthGuard } from '../modules/auth/components/AuthGuard'
import { SessionActivityGuard } from '../modules/auth/components/SessionActivityGuard'
import { useAuthStore } from '../modules/auth/store'
import { profilePaths, transferFlowRoute } from './routePaths'

const LoginPage = lazy(() => import('../modules/auth/pages/LoginPage'))
const DashboardPage = lazy(() => import('../modules/dashboard/pages/DashboardPage'))
const ForceChangePasswordPage = lazy(() => import('../modules/auth/pages/ForceChangePasswordPage'))
const ApprovalPage = lazy(() => import('../modules/approval/pages/ApprovalPage'))
const ProcessOutboxManagementPage = lazy(() => import('../modules/approval/pages/ProcessOutboxManagementPage'))
const AttendancePage = lazy(() => import('../modules/attendance/pages/AttendancePage'))
const AttendanceApplicationPage = lazy(() => import('../modules/attendance/pages/AttendanceApplicationPage'))
const SalaryPage = lazy(() => import('../modules/salary/pages/SalaryPage'))
const ReportPage = lazy(() => import('../modules/report/pages/ReportPage'))
const OrganizationPage = lazy(() => import('../modules/organization-employee/OrganizationPage'))
const TransferPage = lazy(() => import('../modules/transfer/TransferPage'))
const MyResignationIntentsPage = lazy(() => import('../modules/transfer/pages/ResignationIntentsPages').then((module) => ({ default: module.MyResignationIntentsPage })))
const PendingResignationIntentsPage = lazy(() => import('../modules/transfer/pages/ResignationIntentsPages').then((module) => ({ default: module.PendingResignationIntentsPage })))
const ProfilePage = lazy(() => import('../modules/profile/pages/ProfilePage'))
const SystemManagementPage = lazy(() => import('../modules/system/pages/SystemManagementPage'))
const NotificationTemplatePage = lazy(() => import('../modules/system/pages/NotificationTemplatePage'))
const NotificationSendLogsPage = lazy(() => import('../modules/system/pages/NotificationSendLogsPage'))

function PageRoute({ path }: { path: string }) {
  const menus = useAuthStore((state) => state.menus)
  if (!canAccess(path, menus)) return <PermissionDenied />
  return <ScaffoldPage page={pages[path]} />
}

function DynamicPageRoute({ type }: { type: keyof typeof dynamicPages }) {
  const params = useParams()
  const location = useLocation()
  const menus = useAuthStore((state) => state.menus)
  const page = dynamicPages[type]
  const suffix = params.processId ?? params.accountId ?? params.batchId ?? params.roleId
  if (!canAccess(location.pathname, menus)) return <PermissionDenied />
  return <ScaffoldPage page={suffix ? { ...page, description: `${page.description} 当前预览对象：${suffix}` } : page} />
}

function MenuProtectedPage({ path, children }: { path: string; children: ReactNode }) {
  const menus = useAuthStore((state) => state.menus)
  return canAccess(path, menus) ? children : <PermissionDenied />
}

function DashboardRoute() {
  const menus = useAuthStore((state) => state.menus)
  if (!canAccess('/dashboard', menus)) {
    return <ScaffoldPage page={{ title: '暂无菜单权限', eyebrow: '403', description: '请联系系统管理员分配角色和菜单权限。', kind: 'workspace' }} />
  }
  return <DashboardPage />
}

function ApprovalRoute() {
  const menus = useAuthStore((state) => state.menus)
  const permissions = useAuthStore((state) => state.permissions)
  const canQueryApproval = permissions.includes('process:instance:view')
  return canAccess('/approvals', menus) && canQueryApproval ? <ApprovalPage /> : <PermissionDenied />
}

function ProcessOutboxManagementRoute() {
  const permissions = useAuthStore((state) => state.permissions)
  return permissions.includes('process:outbox:manage') ? <ProcessOutboxManagementPage /> : <PermissionDenied />
}

function PermissionProtectedPage({ permission, children }: { permission: string; children: ReactNode }) {
  const permissions = useAuthStore((state) => state.permissions)
  return permissions.includes(permission) ? children : <PermissionDenied />
}

function PermissionDenied() {
  return <ScaffoldPage page={{ title: '无权访问', eyebrow: '403', description: '当前账号没有该页面权限。', kind: 'workspace' }} />
}

function canAccess(path: string, menus: ReturnType<typeof useAuthStore.getState>['menus']): boolean {
  const paths = menus.flatMap(function flatten(menu): string[] {
    return [...(menu.path ? [menu.path] : []), ...menu.children.flatMap(flatten)]
  })
  return paths.some((allowed) => path === allowed || path.startsWith(`${allowed}/`))
}

function MissingPage() {
  const location = useLocation()
  return <ScaffoldPage page={{ title: '页面不存在', eyebrow: '404', description: `未登记路径：${location.pathname}`, kind: 'overview', actions: ['返回工作台'] }} />
}

function PageLoading() {
  return <div className="page-loading"><Spin size="large" /></div>
}

export function AppRouter() {
  return (
    <Suspense fallback={<PageLoading />}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route element={<AuthGuard />}>
          <Route path="/force-change-password" element={<><SessionActivityGuard /><ForceChangePasswordPage /></>} />
          <Route element={<><SessionActivityGuard /><AppLayout /></>}>
            <Route path="/dashboard" element={<DashboardRoute />} />
            <Route path="/attendance/*" element={<MenuProtectedPage path="/attendance"><AttendancePage /></MenuProtectedPage>} />
            <Route path="/me/attendance/leaves/new" element={<PermissionProtectedPage permission="att:leave:apply"><AttendanceApplicationPage kind="leave" /></PermissionProtectedPage>} />
            <Route path="/me/attendance/overtimes/new" element={<PermissionProtectedPage permission="att:overtime:apply"><AttendanceApplicationPage kind="overtime" /></PermissionProtectedPage>} />
            <Route path="/me/attendance/repairs/new" element={<PermissionProtectedPage permission="att:repair:apply"><AttendanceApplicationPage kind="repair" /></PermissionProtectedPage>} />
            <Route path="/salary/*" element={<MenuProtectedPage path="/salary"><SalaryPage /></MenuProtectedPage>} />
            <Route path="/reports" element={<MenuProtectedPage path="/reports"><ReportPage /></MenuProtectedPage>} />
            <Route path="/organization/*" element={<MenuProtectedPage path="/organization"><OrganizationPage /></MenuProtectedPage>} />
            <Route path="/me/resignation-intents" element={<MenuProtectedPage path="/me/resignation-intents"><MyResignationIntentsPage /></MenuProtectedPage>} />
            <Route path="/hr/resignation-intents" element={<MenuProtectedPage path="/hr/resignation-intents"><PendingResignationIntentsPage /></MenuProtectedPage>} />
            <Route path={transferFlowRoute} element={<MenuProtectedPage path="/hr/flows"><TransferPage /></MenuProtectedPage>} />
            <Route path={`${profilePaths.home}/*`} element={<MenuProtectedPage path={profilePaths.home}><ProfilePage /></MenuProtectedPage>} />
            <Route path="/system" element={<MenuProtectedPage path="/system"><SystemManagementPage /></MenuProtectedPage>} />
            <Route path="/system/notifications/templates" element={<MenuProtectedPage path="/system"><NotificationTemplatePage /></MenuProtectedPage>} />
            <Route path="/system/notifications/send-logs" element={<MenuProtectedPage path="/system"><NotificationSendLogsPage /></MenuProtectedPage>} />
            <Route path="/approvals" element={<ApprovalRoute />} />
            <Route path="/approvals/outbox" element={<ProcessOutboxManagementRoute />} />
            {Object.keys(pages).filter((path) => !['/dashboard', '/approvals', '/system', '/profile', '/reports'].includes(path) && !path.startsWith('/attendance') && !path.startsWith('/salary') && !path.startsWith('/organization') && !path.startsWith('/hr/flows') && path !== '/me/resignation-intents' && path !== '/hr/resignation-intents').map((path) => <Route key={path} path={path} element={<PageRoute path={path} />} />)}
            <Route path="/system/roles/:roleId" element={<DynamicPageRoute type="roleDetail" />} />
            <Route path="/approval" element={<Navigate to="/approvals" replace />} />
            <Route path="/organization-employees" element={<Navigate to="/organization" replace />} />
          </Route>
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
        </Route>
        <Route path="*" element={<MissingPage />} />
      </Routes>
    </Suspense>
  )
}
