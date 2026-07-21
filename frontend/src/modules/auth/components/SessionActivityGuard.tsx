import { useEffect } from 'react'
import { useAuthStore } from '../store'
import { broadcastActivity, onRemoteActivity, onRemoteLogout } from '../../../shared/auth/sessionEvents'

const IDLE_TIMEOUT_MS = 30 * 60 * 1000
const ACTIVITY_BROADCAST_INTERVAL_MS = 5_000
const EVENTS: (keyof WindowEventMap)[] = ['pointerdown', 'keydown', 'scroll', 'touchstart']

export function SessionActivityGuard() {
  const logout = useAuthStore((state) => state.logout)
  const clear = useAuthStore((state) => state.clear)
  useEffect(() => {
    let lastActivity = Date.now(); let lastBroadcast = 0; let exiting = false
    const touch = () => {
      const now = Date.now()
      lastActivity = now
      if (now - lastBroadcast >= ACTIVITY_BROADCAST_INTERVAL_MS) {
        lastBroadcast = now
        broadcastActivity(now)
      }
    }
    const leave = async () => {
      if (exiting) return
      exiting = true
      try { await logout() } catch { clear() }
      window.location.assign('/login?reason=inactive')
    }
    const timer = window.setInterval(() => { if (Date.now() - lastActivity >= IDLE_TIMEOUT_MS) void leave() }, 15_000)
    const unsubscribeLogout = onRemoteLogout(() => { clear(); window.location.assign('/login') })
    const unsubscribeActivity = onRemoteActivity((occurredAt) => { lastActivity = Math.max(lastActivity, occurredAt) })
    EVENTS.forEach((event) => window.addEventListener(event, touch, { passive: true }))
    broadcastActivity(lastActivity)
    return () => {
      window.clearInterval(timer)
      EVENTS.forEach((event) => window.removeEventListener(event, touch))
      unsubscribeLogout()
      unsubscribeActivity()
    }
  }, [clear, logout])
  return null
}
