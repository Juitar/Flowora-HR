import { ApartmentOutlined, ArrowRightOutlined, IdcardOutlined, TeamOutlined } from '@ant-design/icons'
import { Alert, Button, Skeleton } from 'antd'
import { useNavigate } from 'react-router-dom'
import { organizationApi } from '../api'
import { OrganizationBanner } from '../OrganizationBanner'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import { useOrganizationQuery } from '../useOrganizationQuery'
import type { Department, OrganizationNode } from '../types'

const flattenDepartments = (departments: Department[]): Department[] => departments.flatMap((department) => [department, ...flattenDepartments(department.children ?? [])])

export default function OrganizationHomePage() {
  const navigate = useNavigate()
  const departmentsQuery = useOrganizationQuery((signal) => organizationApi.departments(signal), [])
  const employeesQuery = useOrganizationQuery((signal) => organizationApi.employees({ statuses: [1, 2, 3], page: 1, pageSize: 5, sortField: 'hireDate', sortOrder: 'DESC' }, signal), [])
  const positionsQuery = useOrganizationQuery((signal) => organizationApi.positions(undefined, signal), [])
  const treeQuery = useOrganizationQuery((signal) => organizationApi.tree(signal), [])
  const departments = flattenDepartments(departmentsQuery.state.data ?? [])
  const featuredDepartments = departments.slice(0, 6)
  const rootNodes = (treeQuery.state.data?.nodes ?? []).filter((node) => node.nodeType === 'DEPARTMENT')
  const previewRoot = rootNodes[0]
  const previewNodes = (previewRoot?.children.length ? previewRoot.children : rootNodes).filter((node) => node.nodeType === 'DEPARTMENT').slice(0, 5)
  const loading = [departmentsQuery, employeesQuery, positionsQuery, treeQuery].every((query) => query.state.status === 'idle' || query.state.status === 'loading')

  return <main className="organization-dashboard">
    <OrganizationBanner headingLevel={2} title="组织概览" description="基于当前有权访问的部门、员工名录、职位目录与组织快照生成；不展示未经接口支持的推算指标。" />
    {loading && <section className="organization-dashboard-loading"><Skeleton active paragraph={{ rows: 8 }} /></section>}
    {!loading && <>
      <section className="organization-dashboard-row organization-dashboard-primary" aria-label="组织概览摘要">
        <article className="organization-insight-card">
          <div className="organization-card-heading"><div><h2>组织脉络 <small>部门层级与组织快照</small></h2><p>当前可访问的部门目录；人员总数以员工名录接口为准。</p></div><ApartmentOutlined /></div>
          {departmentsQuery.state.status === 'success' ? <div className="organization-department-list">{featuredDepartments.map((department, index) => <div className={`organization-department-chip tone-${index % 6}`} key={department.id}><span><ApartmentOutlined /></span><strong title={department.name}>{department.name}</strong><small>第 {department.level} 层</small></div>)}</div> : <DataIssue message={departmentsQuery.state.message} onRetry={departmentsQuery.retry} />}
          <Button className="organization-card-link" type="link" icon={<ArrowRightOutlined />} iconPosition="end" onClick={() => navigate('/organization/tree')}>查看完整组织架构</Button>
        </article>
        <article className="organization-insight-card organization-chart-card">
          <div className="organization-card-heading"><div><h2>人员与职位 <small>名录与目录</small></h2><p>仅汇总服务端返回的可访问记录。</p></div><TeamOutlined /></div>
          <div className="organization-employee-chart">
            <div className="organization-donut" style={{ background: 'conic-gradient(#7588ff 0 100%)' }}><div><strong>{employeesQuery.state.data?.total ?? '--'}</strong><span>员工名录</span></div></div>
            <ul><li><i style={{ background: '#7588ff' }} /><span>可访问部门</span><b>{departmentsQuery.state.status === 'success' ? departments.length : '--'}</b><em>部门</em></li><li><i style={{ background: '#70d5bb' }} /><span>职位目录</span><b>{positionsQuery.state.data?.length ?? '--'}</b><em>职位</em></li><li><i style={{ background: '#b499f2' }} /><span>组织根节点</span><b>{treeQuery.state.status === 'success' ? rootNodes.length : '--'}</b><em>节点</em></li></ul>
          </div>
          <Button className="organization-card-link" type="link" icon={<ArrowRightOutlined />} iconPosition="end" onClick={() => navigate('/organization/employees')}>进入员工名录</Button>
        </article>
      </section>

      <section className="organization-dashboard-row organization-dashboard-secondary" aria-label="组织预览与最新员工">
        <article className="organization-insight-card">
          <div className="organization-card-heading"><div><h2>组织结构预览 <small>服务端快照</small></h2><p>展示根节点及其直属部门，不以单一根节点代替完整结构。</p></div><ApartmentOutlined /></div>
          {treeQuery.state.status === 'success' ? <div className="organization-tree-preview"><div className="organization-leader"><span className="organization-avatar avatar-violet">ORG</span><div><b>{previewRoot?.name ?? '组织快照'}</b><small>{previewNodes.length} 个直属部门</small></div></div><div className="organization-tree-line" /><div className="organization-tree-nodes">{previewNodes.map((node, index) => <TreePreviewNode key={node.nodeId} node={node} tone={index} />)}</div></div> : isLoading(treeQuery.state.status) ? <Skeleton active title={false} paragraph={{ rows: 4 }} /> : <DataIssue message={treeQuery.state.message} onRetry={treeQuery.retry} />}
          <Button className="organization-card-link" type="link" icon={<ArrowRightOutlined />} iconPosition="end" onClick={() => navigate('/organization/tree')}>维护部门层级</Button>
        </article>
        <article className="organization-insight-card organization-directory-card">
          <div className="organization-card-heading"><div><h2>最新入职员工 <small>按入职日期排序</small></h2><p>来自当前数据范围内的员工名录。</p></div><IdcardOutlined /></div>
          {employeesQuery.state.status === 'success' ? <div className="organization-directory-list">{employeesQuery.state.data?.records.length ? employeesQuery.state.data.records.map((employee, index) => <div className="organization-directory-row" key={employee.id}><span className={`organization-avatar avatar-${index % 4}`}>{employee.name.slice(0, 1)}</span><div><b>{employee.name}</b><small>{employee.positionName || '未设置职位'}</small></div><span className="organization-directory-department">{employee.departmentName || '未分配部门'}</span><span className="organization-presence">在册</span></div>) : <FloworaEmptyState title="暂无可展示的员工记录" variant="records" />} </div> : <DataIssue message={employeesQuery.state.message} onRetry={employeesQuery.retry} />}
          <Button className="organization-card-link" type="link" icon={<ArrowRightOutlined />} iconPosition="end" onClick={() => navigate('/organization/employees')}>查看员工名录</Button>
        </article>
      </section>

    </>}
  </main>
}

function TreePreviewNode({ node, tone }: { node: OrganizationNode; tone: number }) { return <div className="organization-tree-node"><b title={node.name}>{node.name}</b><div>{node.managerName ? <span className={`organization-avatar avatar-${tone % 4}`} title={`负责人：${node.managerName}`}>{node.managerName.slice(0, 1)}</span> : <span className="organization-avatar organization-more">--</span>}</div></div> }
function isLoading(status: string) { return status === 'idle' || status === 'loading' }
function DataIssue({ message, onRetry }: { message?: string; onRetry: () => void }) { return <Alert className="organization-fallback-note" type="info" showIcon message="数据暂不可用" description={message ?? '请稍后重试。'} action={<Button size="small" onClick={onRetry}>重试</Button>} /> }
