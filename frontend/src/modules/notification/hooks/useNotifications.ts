import { useCallback, useEffect, useRef, useState } from 'react'
import { notificationApi } from '../api'
import type { NotificationMessage } from '../types'

type NotificationState = {
  messages: NotificationMessage[]
  unreadCount: number
  loading: boolean
  countLoading: boolean
  error: string | null
}

const initialState: NotificationState = {
  messages: [],
  unreadCount: 0,
  loading: false,
  countLoading: false,
  error: null,
}

export function useNotifications(enabled: boolean, refreshIntervalMs = 30_000) {
  const [state, setState] = useState<NotificationState>(initialState)
  const readingIds = useRef(new Set<string>())

  const loadUnreadCount = useCallback(async () => {
    setState((current) => ({ ...current, countLoading: true }))
    try {
      const unreadCount = await notificationApi.unreadCount()
      setState((current) => ({ ...current, unreadCount }))
    } finally {
      setState((current) => ({ ...current, countLoading: false }))
    }
  }, [])

  const reload = useCallback(async () => {
    setState((current) => ({ ...current, loading: true, error: null }))
    try {
      const [messages, unreadCount] = await Promise.all([notificationApi.list(), notificationApi.unreadCount()])
      setState((current) => ({ ...current, messages, unreadCount, error: null }))
    } catch (error) {
      setState((current) => ({
        ...current,
        error: error instanceof Error ? error.message : '通知加载失败，请稍后重试',
      }))
    } finally {
      setState((current) => ({ ...current, loading: false }))
    }
  }, [])

  useEffect(() => {
    if (enabled) void reload()
  }, [enabled, reload])

  useEffect(() => {
    if (!enabled || refreshIntervalMs <= 0) return
    const timer = window.setInterval(() => { void reload() }, refreshIntervalMs)
    return () => window.clearInterval(timer)
  }, [enabled, refreshIntervalMs, reload])

  const markRead = useCallback(async (message: NotificationMessage): Promise<boolean> => {
    if (message.readStatus === 'READ') return true
    if (readingIds.current.has(message.id)) return false
    readingIds.current.add(message.id)

    let updated = false
    setState((current) => {
      const target = current.messages.find((item) => item.id === message.id)
      if (!target || target.readStatus === 'READ') return current
      updated = true
      return {
        ...current,
        messages: current.messages.map((item) => item.id === message.id
          ? { ...item, readStatus: 'READ', readTime: new Date().toISOString() }
          : item),
        unreadCount: Math.max(0, current.unreadCount - 1),
      }
    })

    try {
      await notificationApi.markRead(message.id)
      try {
        await loadUnreadCount()
      } catch {
        // The write succeeded. Keep the optimistic state if count reconciliation is temporarily unavailable.
      }
      return true
    } catch (error) {
      if (updated) {
        setState((current) => ({
          ...current,
          messages: current.messages.map((item) => item.id === message.id
            ? { ...item, readStatus: 'UNREAD', readTime: message.readTime }
            : item),
          unreadCount: current.unreadCount + 1,
        }))
      }
      throw error
    } finally {
      readingIds.current.delete(message.id)
    }
  }, [loadUnreadCount])

  const markAllRead = useCallback(async () => {
    await notificationApi.markAllRead()
    setState((current) => ({
      ...current,
      messages: current.messages.map((message) => ({ ...message, readStatus: 'READ' })),
      unreadCount: 0,
    }))
    await loadUnreadCount()
  }, [loadUnreadCount])

  return { ...state, reload, markRead, markAllRead }
}

export function useNotificationUnreadCount(enabled: boolean) {
  const [unreadCount, setUnreadCount] = useState(0)

  const refreshUnreadCount = useCallback(async () => {
    try {
      setUnreadCount(await notificationApi.unreadCount())
    } catch {
      // The drawer preserves the actionable error state. A failed badge refresh must not block the shell.
    }
  }, [])

  useEffect(() => {
    if (enabled) void refreshUnreadCount()
  }, [enabled, refreshUnreadCount])

  return { unreadCount, setUnreadCount, refreshUnreadCount }
}
