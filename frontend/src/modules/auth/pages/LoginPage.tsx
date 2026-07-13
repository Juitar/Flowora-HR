import { Button, Card, Form, Input, Typography } from 'antd'
import { useNavigate } from 'react-router-dom'

export default function LoginPage() {
  const navigate = useNavigate()
  return (
    <main className="login-page">
      <Card title="Flowora HR 登录" className="login-card">
        <Typography.Paragraph type="secondary">使用工号和密码登录系统。</Typography.Paragraph>
        <Form layout="vertical" onFinish={() => navigate('/dashboard')}>
          <Form.Item label="工号" name="employeeNo" rules={[{ required: true, message: '请输入工号' }]}>
            <Input placeholder="请输入工号" />
          </Form.Item>
          <Form.Item label="密码" name="password" rules={[{ required: true, message: '请输入密码' }]}>
            <Input.Password placeholder="请输入密码" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block>登录</Button>
        </Form>
      </Card>
    </main>
  )
}
