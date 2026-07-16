import { Spin } from 'antd'
import { useEffect } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuthStore } from '../store'

export function AuthGuard() {
  const location = useLocation()
  const { initialized, user, forceChangePassword, initialize } = useAuthStore()

  useEffect(() => {
    if (!initialized) void initialize()
  }, [initialize, initialized])

  if (!initialized) return <div className="page-loading"><Spin size="large" /></div>
  if (!user) {
    const redirect = `${location.pathname}${location.search}`
    return <Navigate to={`/login?redirect=${encodeURIComponent(redirect)}`} replace />
  }
  if (forceChangePassword && location.pathname !== '/force-change-password') return <Navigate to="/force-change-password" replace />
  if (!forceChangePassword && location.pathname === '/force-change-password') return <Navigate to="/dashboard" replace />
  return <Outlet />
}
