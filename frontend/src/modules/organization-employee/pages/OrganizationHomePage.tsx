import { CrownOutlined } from '@ant-design/icons'
import { Alert, Button, Skeleton, Tag } from 'antd'
import { useNavigate } from 'react-router-dom'
import { organizationApi } from '../api'
import { useOrganizationQuery } from '../useOrganizationQuery'
import { OrganizationBanner } from '../OrganizationBanner'

export default function OrganizationHomePage() {
  const navigate = useNavigate()
  const treeQuery = useOrganizationQuery((signal) => organizationApi.tree(signal), [])
  const isLoading = treeQuery.state.status === 'idle' || treeQuery.state.status === 'loading'

  return <main className="organization-dashboard">
    <OrganizationBanner headingLevel={2} title="组织概览" description="部门、职位和人员信息均从业务接口读取；未提供的数据不会用本地示例替代。" />
    {isLoading && <section className="organization-dashboard-loading"><Skeleton active paragraph={{ rows: 8 }} /></section>}
    {treeQuery.state.status === 'success' && <section className="organization-workspace"><h2>组织结构</h2><p>当前组织树已加载，可进入组织架构页查看节点、部门和员工关系。</p><Button type="primary" onClick={() => navigate('/organization/tree')}>进入组织架构</Button></section>}
    {['empty', 'error', 'forbidden', 'unavailable'].includes(treeQuery.state.status) && <Alert type={treeQuery.state.status === 'forbidden' ? 'warning' : 'info'} showIcon message={treeQuery.state.status === 'forbidden' ? '无权查看组织数据' : '组织数据暂不可用'} description={treeQuery.state.message ?? '后端未返回组织数据，请稍后重试。'} action={<Button size="small" onClick={treeQuery.retry}>重试</Button>} />}
  </main>
}
