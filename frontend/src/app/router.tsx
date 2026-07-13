import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { Spin } from 'antd'
import { AppLayout } from '../layouts/AppLayout'

const LoginPage = lazy(() => import('../modules/auth/pages/LoginPage'))
const DashboardPage = lazy(() => import('../modules/dashboard/pages/DashboardPage'))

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
        </Route>
        <Route path="/" element={<Navigate to="/dashboard" replace />} />
        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </Suspense>
  )
}
