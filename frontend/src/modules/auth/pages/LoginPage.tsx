import { Button, Checkbox, ConfigProvider, Form, Input, Typography, theme } from 'antd'
import { LockOutlined, MoonOutlined, SafetyCertificateOutlined, SunOutlined, UserOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { useThemeStore } from '../../../shared/utils/themeStore'
import { FloraAgent } from '../../../shared/components/FloraAgent'
import LeafBlue from '../../../assets/illustrations/elements/leaf-variants/leaf-blue.svg?react'
import LeafPurple from '../../../assets/illustrations/elements/leaf-variants/leaf-purple.svg?react'
import HeroMain from '../../../assets/illustrations/heroes/hero_main.svg?react'
import HeroMain3 from '../../../assets/illustrations/heroes/hero_main3.svg?react'

const lightTheme = {
  algorithm: theme.defaultAlgorithm,
  token: {
    colorPrimary: '#5273f5',
    borderRadius: 14,
  },
}

const darkTheme = {
  algorithm: theme.darkAlgorithm,
  token: {
    colorPrimary: '#5273f5',
    borderRadius: 14,
  },
}

export default function LoginPage() {
  const navigate = useNavigate()
  const handleLogin = () => navigate('/dashboard')
  const { themeMode, toggleTheme } = useThemeStore()

  return (
    <ConfigProvider theme={themeMode === 'light' ? lightTheme : darkTheme}>
      <div className={`flowora-app-container flowora-${themeMode}`}>
        <main className="login-page-inner">
          <Button
            type="text"
            shape="circle"
            icon={themeMode === 'light' ? <MoonOutlined /> : <SunOutlined />}
            onClick={toggleTheme}
            title={themeMode === 'light' ? '切换到深色模式' : '切换到浅色模式'}
            className="theme-toggle-btn login-theme-btn"
          />
          <section className="login-intro">
            <LeafBlue className="login-leaf login-leaf-blue" />
            <LeafPurple className="login-leaf login-leaf-purple" />
            <LeafPurple className="login-heading-leaf login-heading-leaf-brand" />
            <LeafBlue className="login-heading-leaf login-heading-leaf-title" />
            <div className="login-brand">
              <span className="brand-mark"><i /><i /><i /></span>Flowora HR
            </div>
            <Typography.Title level={1}>以人为本，让组织与成长更有温度</Typography.Title>
            <Typography.Paragraph>欢迎回来，开启今天的人事旅程</Typography.Paragraph>
            <div className="login-bot">
              <FloraAgent state="happy" size={54} />
            </div>
          </section>
          <section className="login-panel">
            <Typography.Title level={2}>登录 Flowora HR</Typography.Title>
            <Typography.Paragraph type="secondary" className="login-subtitle">
              登录功能稍后接入，当前提交后直接进入页面预览。
            </Typography.Paragraph>
            <Form layout="vertical" onFinish={handleLogin}>
              <Form.Item name="employeeNo" rules={[{ required: true, message: '请输入工号' }]}>
                <Input size="large" prefix={<UserOutlined />} placeholder="请输入工号" />
              </Form.Item>
              <Form.Item name="password" rules={[{ required: true, message: '请输入密码' }]}>
                <Input.Password size="large" prefix={<LockOutlined />} placeholder="请输入密码" />
              </Form.Item>
              <div className="login-options">
                <Checkbox>记住我</Checkbox>
                <Button type="link">忘记密码？</Button>
              </div>
              <Button size="large" type="primary" htmlType="submit" block>
                进入页面预览
              </Button>
            </Form>
            <div className="login-security">
              <SafetyCertificateOutlined /> 数据加密传输 · 多重安全防护
            </div>
          </section>
          <HeroMain3 className="login-hero-art login-hero-art-left" />
          <HeroMain className="login-hero-art" />
        </main>
      </div>
    </ConfigProvider>
  )
}
