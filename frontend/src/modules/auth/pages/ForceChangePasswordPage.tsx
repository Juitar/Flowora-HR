import { LockOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Form, Input, Typography, message } from 'antd'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuthStore } from '../store'

type PasswordForm = { currentPassword: string; newPassword: string; confirmPassword: string }

export default function ForceChangePasswordPage() {
  const navigate = useNavigate()
  const [form] = Form.useForm<PasswordForm>()
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const changePassword = useAuthStore((state) => state.changePassword)
  const submit = async (values: PasswordForm) => {
    setLoading(true); setError(null)
    try {
      await changePassword(values)
      message.success('密码修改成功，请重新登录')
      navigate('/login', { replace: true })
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : '密码修改失败')
      form.resetFields()
    } finally { setLoading(false) }
  }
  return <div className="force-password-page"><Card className="force-password-card">
    <Typography.Title level={2}>首次登录，请修改密码</Typography.Title>
    <Typography.Paragraph type="secondary">新密码需为 8–128 位，并同时包含大小写字母和数字。</Typography.Paragraph>
    {error && <Alert type="error" showIcon message={error} closable onClose={() => setError(null)} />}
    <Form form={form} layout="vertical" onFinish={submit}>
      <Form.Item label="当前密码" name="currentPassword" rules={[{ required: true }]}><Input.Password prefix={<LockOutlined />} autoComplete="current-password" /></Form.Item>
      <Form.Item label="新密码" name="newPassword" rules={[{ required: true, min: 8, max: 128 }]}><Input.Password prefix={<LockOutlined />} autoComplete="new-password" /></Form.Item>
      <Form.Item label="确认新密码" name="confirmPassword" dependencies={['newPassword']} rules={[{ required: true }, ({ getFieldValue }) => ({ validator(_, value) { return !value || getFieldValue('newPassword') === value ? Promise.resolve() : Promise.reject(new Error('两次输入的新密码不一致')) } })]}><Input.Password prefix={<LockOutlined />} autoComplete="new-password" /></Form.Item>
      <Button type="primary" htmlType="submit" block loading={loading}>修改密码并重新登录</Button>
    </Form>
  </Card></div>
}
