import { ArrowRightOutlined, CalculatorOutlined, FileDoneOutlined, ProfileOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { Button, Card, Steps, Tag } from 'antd'
import { Link } from 'react-router-dom'
import { SalaryShell } from '../components/SalaryShell'
import { useAuthStore } from '../../auth/store'
import { hasAnyPermission } from '../../../shared/auth/access'

export default function SalaryOverviewPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canManageAccounts = hasAnyPermission(permissions, ['salary:account:manage'])
  const canManageItems = hasAnyPermission(permissions, ['salary:item:manage'])
  const canViewBatches = hasAnyPermission(permissions, ['salary:batch:create', 'salary:batch:calculate', 'salary:batch:submit', 'salary:batch:audit'])
  return <SalaryShell title="薪资管理" description="从账套规则到算薪、审批、发布和实发，每个金额均以后端快照和状态机为准。">
    <section className="salary-overview-grid">
      {(canManageAccounts || canManageItems) && <Card className="salary-entry-card salary-entry-card--primary" bordered={false}><div className="salary-entry-head"><span><ProfileOutlined /></span><Tag>配置</Tag></div><h2>薪资账套与薪资项</h2><p>维护适用范围、公式、固定金额与人工可调整性。</p>{canManageAccounts && <Button type="link"><Link to="/salary/accounts">进入账套 <ArrowRightOutlined /></Link></Button>}</Card>}
      {canViewBatches && <Card className="salary-entry-card" bordered={false}><div className="salary-entry-head"><span><CalculatorOutlined /></span><Tag>批次</Tag></div><h2>算薪批次</h2><p>查看计算结果、尝试记录、人工调整和审批进度。</p><Button type="link"><Link to="/salary/batches">进入批次 <ArrowRightOutlined /></Link></Button></Card>}
      <aside className="salary-flow-card"><div><SafetyCertificateOutlined /><span>后端控制</span></div><h2>批次生命周期</h2><Steps direction="vertical" size="small" current={-1} items={[{ title: '创建与计算', description: '锁定考勤月报，保存档案与薪资快照' }, { title: '审批与发布', description: '异常门禁、审批回调与工资条发布' }, { title: '实发与归档', description: '支付参考号、实际成本口径与归档锁定' }]} /></aside>
      <aside className="salary-principle-card"><FileDoneOutlined /><h2>不在前端算工资</h2><p>页面只展示实际返回的应发、扣减、个税和实发金额，不通过公式或明细在浏览器中重算。</p></aside>
    </section>
  </SalaryShell>
}
