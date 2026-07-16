import { EyeInvisibleOutlined, EyeOutlined } from '@ant-design/icons'
import { Button, Tooltip } from 'antd'
import { createContext, type ReactNode, useContext, useEffect, useMemo, useState } from 'react'

type AmountPrivacyValue = { revealed: boolean; toggle: () => void }
const AmountPrivacyContext = createContext<AmountPrivacyValue | null>(null)

export function AmountPrivacyProvider({ children }: { children: ReactNode }) {
  const [revealed, setRevealed] = useState(false)
  useEffect(() => {
    if (!revealed) return
    const hide = () => setRevealed(false)
    const hideWhenInvisible = () => { if (document.hidden) hide() }
    const timeout = window.setTimeout(hide, 60_000)
    window.addEventListener('blur', hide)
    document.addEventListener('visibilitychange', hideWhenInvisible)
    return () => { window.clearTimeout(timeout); window.removeEventListener('blur', hide); document.removeEventListener('visibilitychange', hideWhenInvisible) }
  }, [revealed])
  const value = useMemo(() => ({ revealed, toggle: () => setRevealed((current) => !current) }), [revealed])
  return <AmountPrivacyContext.Provider value={value}>{children}</AmountPrivacyContext.Provider>
}

export function useAmountPrivacy() {
  const value = useContext(AmountPrivacyContext)
  if (!value) throw new Error('AmountPrivacyProvider is required')
  return value
}

export function AmountPrivacyToggle() {
  const { revealed, toggle } = useAmountPrivacy()
  const title = revealed ? '隐藏报表金额' : '显示报表金额（60 秒后自动隐藏）'
  return <Tooltip title={title}><Button aria-label={title} aria-pressed={revealed} icon={revealed ? <EyeInvisibleOutlined /> : <EyeOutlined />} onClick={toggle}>{revealed ? '隐藏金额' : '显示金额'}</Button></Tooltip>
}

export function SensitiveAmount({ value, formatter }: { value?: number | null; formatter: (value?: number | null) => string }) {
  const { revealed } = useAmountPrivacy()
  return <span className="sensitive-amount" aria-label={revealed ? formatter(value) : '金额已隐藏'}>{revealed ? formatter(value) : '¥ ••••••'}</span>
}
