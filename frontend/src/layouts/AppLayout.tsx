import { DashboardOutlined, LogoutOutlined } from '@ant-design/icons'
import { Button, Layout, Menu, Typography } from 'antd'
import { Outlet, useNavigate } from 'react-router-dom'

const { Header, Sider, Content } = Layout

export function AppLayout() {
  const navigate = useNavigate()
  return (
    <Layout className="app-layout">
      <Sider breakpoint="lg" collapsedWidth="0">
        <div className="brand">Flowora HR</div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={['dashboard']}
          items={[{ key: 'dashboard', icon: <DashboardOutlined />, label: '工作台' }]}
          onClick={() => navigate('/dashboard')}
        />
      </Sider>
      <Layout>
        <Header className="topbar">
          <Typography.Text>HRMS 管理后台</Typography.Text>
          <Button type="text" icon={<LogoutOutlined />}>退出登录</Button>
        </Header>
        <Content className="page-content"><Outlet /></Content>
      </Layout>
    </Layout>
  )
}
