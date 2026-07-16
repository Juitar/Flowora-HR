import { useCallback, useEffect, useState } from 'react'
import { authApi } from '../api'
import type { Captcha } from '../types'

export function useCaptcha() {
  const [captcha, setCaptcha] = useState<Captcha | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const refresh = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      setCaptcha(await authApi.captcha())
    } catch {
      setCaptcha(null)
      setError('验证码加载失败，请检查网络后重试')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void refresh()
  }, [refresh])

  return { captcha, loading, error, refresh, clearError: () => setError(null) }
}
