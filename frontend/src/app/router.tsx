import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes, useLocation, useParams } from 'react-router-dom'
import { Spin } from 'antd'
import { AppLayout } from '../layouts/AppLayout'
import { dynamicPages, pages } from './pageRegistry'
import { ScaffoldPage } from '../shared/components/ScaffoldPage'

const LoginPage = lazy(() => import('../modules/auth/pages/LoginPage'))
const DashboardPage = lazy(() => import('../modules/dashboard/pages/DashboardPage'))
const AttendancePage = lazy(() => import('../modules/attendance/pages/AttendancePage'))
const SalaryPage = lazy(() => import('../modules/salary/pages/SalaryPage'))
const ReportPage = lazy(() => import('../modules/report/pages/ReportPage'))

function PageRoute({ path }: { path: string }) {
  return <ScaffoldPage page={pages[path]} />
}

function DynamicPageRoute({ type }: { type: keyof typeof dynamicPages }) {
  const params = useParams()
  const page = dynamicPages[type]
  const suffix = params.processId ?? params.accountId ?? params.batchId ?? params.roleId
  return <ScaffoldPage page={suffix ? { ...page, description: `${page.description} 当前预览对象：${suffix}` } : page} />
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
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/attendance/*" element={<AttendancePage />} />
          <Route path="/salary/*" element={<SalaryPage />} />
          <Route path="/reports" element={<ReportPage />} />
          {Object.keys(pages).filter((path) => path !== '/dashboard' && !path.startsWith('/attendance') && !path.startsWith('/salary') && path !== '/reports').map((path) => <Route key={path} path={path} element={<PageRoute path={path} />} />)}
          <Route path="/hr/flows/:processId" element={<DynamicPageRoute type="flowDetail" />} />
          <Route path="/system/roles/:roleId" element={<DynamicPageRoute type="roleDetail" />} />
          <Route path="/approval" element={<Navigate to="/approvals" replace />} />
          <Route path="/organization-employees" element={<Navigate to="/organization" replace />} />
          </Route>
        <Route path="/" element={<Navigate to="/dashboard" replace />} />
        <Route path="*" element={<MissingPage />} />
      </Routes>
    </Suspense>
  )
}
