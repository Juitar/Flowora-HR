import { LockOutlined, MoonOutlined, SafetyCertificateOutlined, SunOutlined, UserOutlined } from '@ant-design/icons'
import { Alert, Button, ConfigProvider, Form, Input, Typography, message, theme } from 'antd'
import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import HeroMain from '../../../assets/illustrations/heroes/hero_main.svg?react'
import HeroMain3 from '../../../assets/illustrations/heroes/hero_main3.svg?react'
import LeafBlue from '../../../assets/illustrations/elements/leaf-variants/leaf-blue.svg?react'
import LeafPurple from '../../../assets/illustrations/elements/leaf-variants/leaf-purple.svg?react'
import { FloraAgent } from '../../../shared/components/FloraAgent'
import { useThemeStore } from '../../../shared/utils/themeStore'
import { useAuthStore } from '../store'
import { useCaptcha } from '../hooks/useCaptcha'

const lightTheme = {
  algorithm: theme.defaultAlgorithm,
  token: { colorPrimary: '#5273f5', borderRadius: 14 },
}

const darkTheme = {
  algorithm: theme.darkAlgorithm,
  token: { colorPrimary: '#5273f5', borderRadius: 14 },
}

type LoginForm = {
  employeeNo: string
  password: string
  captchaCode: string
}

export default function LoginPage() {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const [form] = Form.useForm<LoginForm>()
  const [error, setError] = useState<string | null>(null)
  const { login, loading, user, forceChangePassword } = useAuthStore()
  const menus = useAuthStore((state) => state.menus)
  const {
    captcha,
    loading: captchaLoading,
    error: captchaError,
    refresh: refreshCaptcha,
    clearError: clearCaptchaError,
  } = useCaptcha()
  const { themeMode, toggleTheme } = useThemeStore()

  useEffect(() => {
    if (user && !forceChangePassword) {
      navigate(safeRedirect(searchParams.get('redirect'), menus), { replace: true })
    }
  }, [forceChangePassword, menus, navigate, searchParams, user])

  const handleLogin = async (values: LoginForm) => {
    if (!captcha) return
    setError(null)
    try {
      await login({ ...values, captchaKey: captcha.captchaKey })
      if (useAuthStore.getState().forceChangePassword) {
        navigate('/force-change-password', { replace: true })
      } else {
        message.success('登录成功')
      }
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : '登录失败，请重试')
      form.setFieldsValue({ password: '', captchaCode: '' })
    } finally {
      await refreshCaptcha()
    }
  }

  return (
    <ConfigProvider theme={themeMode === 'light' ? lightTheme : darkTheme}>
      <div className={`flowora-app-container flowora-${themeMode}`}>
        <main className="login-page-inner">
          <Button
            type="text"
            shape="circle"
            icon={themeMode === 'light' ? <MoonOutlined /> : <SunOutlined />}
            onClick={toggleTheme}
            aria-label={themeMode === 'light' ? '切换到深色模式' : '切换到浅色模式'}
            className="theme-toggle-btn login-theme-btn"
          />
          <section className="login-intro">
            <LeafBlue className="login-leaf login-leaf-blue" />
            <LeafPurple className="login-leaf login-leaf-purple" />
            <LeafPurple className="login-heading-leaf login-heading-leaf-brand" />
            <LeafBlue className="login-heading-leaf login-heading-leaf-title" />
            <div className="login-brand"><span className="brand-mark"><i /><i /><i /></span>Flowora HR</div>
            <Typography.Title level={1}>以人为本，让组织与成长更有温度</Typography.Title>
            <Typography.Paragraph>欢迎回来，开启今天的人事旅程</Typography.Paragraph>
            <div className="login-bot"><FloraAgent state="happy" size={54} /></div>
          </section>
          <section className="login-panel">
            <Typography.Title level={2}>登录 Flowora HR</Typography.Title>
            <Typography.Paragraph type="secondary" className="login-subtitle">
              使用工号和密码登录，系统将根据你的角色加载可访问菜单。
            </Typography.Paragraph>
            {(error || captchaError) && (
              <Alert
                type="error"
                showIcon
                message={error || captchaError}
                closable
                onClose={() => {
                  setError(null)
                  clearCaptchaError()
                }}
              />
            )}
            <Form<LoginForm> form={form} layout="vertical" onFinish={handleLogin} autoComplete="off">
              <Form.Item label="工号" name="employeeNo" rules={[{ required: true, message: '请输入工号' }]}>
                <Input size="large" prefix={<UserOutlined />} placeholder="请输入工号" />
              </Form.Item>
              <Form.Item label="密码" name="password" rules={[{ required: true, message: '请输入密码' }]}>
                <Input.Password size="large" prefix={<LockOutlined />} placeholder="请输入密码" />
              </Form.Item>
              <Form.Item label="验证码" required>
                <div className="login-captcha-row">
                  <Form.Item name="captchaCode" noStyle rules={[{ required: true, message: '请输入验证码' }]}>
                    <Input size="large" maxLength={16} placeholder="请输入验证码" />
                  </Form.Item>
                  <Button
                    className="login-captcha-image"
                    loading={captchaLoading}
                    onClick={() => void refreshCaptcha()}
                    aria-label="刷新验证码"
                  >
                    {captcha ? <img src={captcha.imageBase64} alt="图形验证码" /> : '重新加载'}
                  </Button>
                </div>
              </Form.Item>
              <Button size="large" type="primary" htmlType="submit" block loading={loading} disabled={!captcha}>
                登录
              </Button>
            </Form>
            <div className="login-security"><SafetyCertificateOutlined /> 数据加密传输 · 多重安全防护</div>
          </section>
          <HeroMain3 className="login-hero-art login-hero-art-left" />
          <HeroMain className="login-hero-art" />
        </main>
      </div>
    </ConfigProvider>
  )
}

function safeRedirect(requested: string | null, menus: ReturnType<typeof useAuthStore.getState>['menus']): string {
  if (!requested || !requested.startsWith('/') || requested.startsWith('//')) return '/dashboard'
  const pathname = requested.split(/[?#]/, 1)[0]
  const allowedPaths = menus.flatMap(function flatten(menu): string[] {
    return [...(menu.path ? [menu.path] : []), ...menu.children.flatMap(flatten)]
  })
  return allowedPaths.some((allowed) => pathname === allowed || pathname.startsWith(`${allowed}/`))
    ? requested
    : '/dashboard'
}
