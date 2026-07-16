import { useEffect } from 'react'
import { useAuthStore } from '../store'
import { onRemoteLogout } from '../../../shared/auth/sessionEvents'

const IDLE_TIMEOUT_MS = 30 * 60 * 1000
const EVENTS: (keyof WindowEventMap)[] = ['pointerdown', 'keydown', 'scroll', 'touchstart']

export function SessionActivityGuard() {
  const logout = useAuthStore((state) => state.logout)
  const clear = useAuthStore((state) => state.clear)
  useEffect(() => {
    let lastActivity = Date.now(); let exiting = false
    const touch = () => { lastActivity = Date.now() }
    const leave = async () => {
      if (exiting) return
      exiting = true
      try { await logout() } catch { clear() }
      window.location.assign('/login?reason=inactive')
    }
    const timer = window.setInterval(() => { if (Date.now() - lastActivity >= IDLE_TIMEOUT_MS) void leave() }, 15_000)
    const unsubscribe = onRemoteLogout(() => { clear(); window.location.assign('/login') })
    EVENTS.forEach((event) => window.addEventListener(event, touch, { passive: true }))
    return () => { window.clearInterval(timer); EVENTS.forEach((event) => window.removeEventListener(event, touch)); unsubscribe() }
  }, [clear, logout])
  return null
}
