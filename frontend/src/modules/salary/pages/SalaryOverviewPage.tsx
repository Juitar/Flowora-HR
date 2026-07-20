import { ArrowRightOutlined, CalculatorOutlined, EyeOutlined, ProfileOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { Button, Card, DatePicker, Steps, Statistic, Tag } from 'antd'
import dayjs from 'dayjs'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { salaryApi } from '../api/salaryApi'
import { SensitiveAmount, useAmountPrivacy } from '../components/AmountPrivacy'
import { SalaryChangeDistributionChart, SalaryCostTrendChart, SalaryItemCompositionChart, SalaryNetTrendChart, SalaryStatusChart } from '../components/SalaryOverviewCharts'
import { SalaryShell } from '../components/SalaryShell'
import { SalaryState } from '../components/SalaryState'
import { useSalaryQuery } from '../hooks/useSalaryQuery'
import { useAuthStore } from '../../auth/store'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'

const money = (value?: number | null) => value == null ? '--' : `¥ ${Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`

export default function SalaryOverviewPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canManageAccounts = hasAnySalaryPermission(permissions, salaryPermissions.accountManage)
  const canViewBatches = hasAnySalaryPermission(permissions, salaryPermissions.batchList)
  const [month, setMonth] = useState(dayjs().format('YYYY-MM'))
  const query = useSalaryQuery((signal) => salaryApi.overview(month, signal), [month])
  const data = query.state.data
  const { revealed } = useAmountPrivacy()
  return <SalaryShell title="薪资管理" description="从账套规则到算薪、审批、发布和实发，每个金额均以后端快照和状态机为准。" extra={<DatePicker picker="month" allowClear={false} value={dayjs(month)} onChange={(value) => value && setMonth(value.format('YYYY-MM'))} />}>
    <section className="salary-overview-grid">
      {canManageAccounts && <Card className="salary-entry-card salary-entry-card--primary" bordered={false}><div className="salary-entry-head"><span><ProfileOutlined /></span><Tag className="salary-entry-state" bordered={false}>配置</Tag></div><h2>薪资账套与薪资项</h2><p>维护适用范围、公式、固定金额与人工可调整性。</p><Button type="link"><Link to="/salary/accounts">进入账套 <ArrowRightOutlined /></Link></Button></Card>}
      {canViewBatches && <Card className="salary-entry-card" bordered={false}><div className="salary-entry-head"><span><CalculatorOutlined /></span><Tag className="salary-entry-state" bordered={false}>批次</Tag></div><h2>算薪批次</h2><p>查看计算结果、尝试记录、人工调整和审批进度。</p><Button type="link"><Link to="/salary/batches">进入批次 <ArrowRightOutlined /></Link></Button></Card>}
      <aside className="salary-flow-card"><div><SafetyCertificateOutlined /><span>后端控制</span></div><h2>批次生命周期</h2><Steps direction="vertical" size="small" current={-1} items={[{ title: '创建与计算', description: '锁定考勤月报，保存档案与薪资快照' }, { title: '审批与发布', description: '异常门禁、审批回调与工资条发布' }, { title: '实发与归档', description: '支付参考号、实际成本口径与归档锁定' }]} /></aside>
    </section>
    <section className="salary-overview-data" aria-label="薪资总览数据"><SalaryState status={query.state.status} message={query.state.message} onRetry={query.retry}>{data && <><div className="salary-overview-metrics"><Card bordered={false}><Statistic title="薪资批次" value={data.batchCount} suffix="个" /></Card><Card bordered={false}><Statistic title="计薪员工" value={data.employeeCount} suffix="人" /></Card>{[['应发合计', data.totalGrossSalary], ['扣减合计', data.totalDeduction], ['个税合计', data.totalTax], ['实发合计', data.totalNetSalary]].map(([title, value]) => <Card bordered={false} key={String(title)}><span className="salary-metric-label">{title}</span><strong><SensitiveAmount value={Number(value)} formatter={money} /></strong></Card>)}</div><div className="salary-overview-charts"><Card title="本月批次状态" bordered={false}><SalaryStatusChart data={data.statusDistribution} /></Card><Card title="近 6 个月实发结果" bordered={false}>{revealed ? <SalaryNetTrendChart data={data.netSalaryTrend} /> : <div className="salary-private-chart"><EyeOutlined /><span>金额已隐藏</span><small>点击页面右上角“显示金额”查看趋势</small></div>}</Card><Card title="近 6 个月应发与实发" bordered={false}>{revealed ? <SalaryCostTrendChart data={data.costTrend} /> : <div className="salary-private-chart"><EyeOutlined /><span>金额已隐藏</span><small>点击页面右上角“显示金额”查看趋势</small></div>}</Card><Card title="本月应发收入项目构成" bordered={false}>{revealed ? <SalaryItemCompositionChart data={data.itemComposition} /> : <div className="salary-private-chart"><EyeOutlined /><span>金额已隐藏</span><small>点击页面右上角“显示金额”查看构成</small></div>}</Card><Card title="实发薪资变动分布" bordered={false}>{revealed ? <SalaryChangeDistributionChart data={data.salaryChangeDistribution} /> : <div className="salary-private-chart"><EyeOutlined /><span>金额已隐藏</span><small>点击页面右上角“显示金额”查看分布</small></div>}</Card></div></>}</SalaryState></section>
  </SalaryShell>
}
