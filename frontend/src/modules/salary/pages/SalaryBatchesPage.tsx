import { useState } from 'react'
import { Button, DatePicker, Select, Space, Table, Tag, Tooltip } from 'antd'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { Link } from 'react-router-dom'
import { SalaryShell } from '../components/SalaryShell'
import { SalaryState } from '../components/SalaryState'
import { salaryApi } from '../api/salaryApi'
import { useSalaryQuery } from '../hooks/useSalaryQuery'
import type { SalaryBatch } from '../types/salary'
import { useAuthStore } from '../../auth/store'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'
import { SensitiveAmount } from '../components/AmountPrivacy'

export const batchStatusMeta: Record<string, { label: string; color: string }> = {
  DRAFT: { label: '草稿', color: 'default' }, CALCULATING: { label: '计算中', color: 'processing' }, RETRYING: { label: '自动重试', color: 'processing' },
  FAILED: { label: '计算失败', color: 'error' }, BLOCKED: { label: '已阻塞', color: 'error' }, CALCULATED: { label: '已计算', color: 'blue' },
  APPROVING: { label: '审批中', color: 'processing' }, REJECTED: { label: '已驳回', color: 'warning' }, APPROVED: { label: '已审批', color: 'success' },
  PUBLISHED: { label: '已发布', color: 'cyan' }, PAID: { label: '已实发', color: 'success' }, LOCKED: { label: '已归档', color: 'purple' }, CANCELED: { label: '已撤销', color: 'default' },
}

export function money(value?: number | null) { return value == null ? '--' : new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY' }).format(value) }

export default function SalaryBatchesPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canCreate = hasAnySalaryPermission(permissions, salaryPermissions.batchCreate)
  const canViewDetails = hasAnySalaryPermission(permissions, salaryPermissions.batchDetails)
  const [month, setMonth] = useState(dayjs().startOf('month'))
  const [status, setStatus] = useState<string>()
  const [page, setPage] = useState(1)
  const query = useSalaryQuery((signal) => salaryApi.batches({ page, size: 20, month: month.format('YYYY-MM'), status }, signal), [page, month.format('YYYY-MM'), status])
  return <SalaryShell title="算薪批次" description="跟踪计算、重试、审批、发布、实发与归档进度，失败原因保留服务端原始语义。" extra={canCreate ? <Tooltip title="创建批次需要受控员工候选与数据范围服务。"><Button disabled icon={<PlusOutlined />}>新建批次</Button></Tooltip> : undefined}>
    <section className="salary-workspace-card"><div className="salary-toolbar"><Space wrap><DatePicker picker="month" allowClear={false} value={month} onChange={(value) => { if (value) { setMonth(value); setPage(1) } }} /><Select allowClear placeholder="批次状态" value={status} onChange={(value) => { setStatus(value); setPage(1) }} options={Object.entries(batchStatusMeta).map(([value, item]) => ({ value, label: item.label }))} /></Space><Button icon={<ReloadOutlined />} onClick={query.retry} /></div><SalaryState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<SalaryBatch> rowKey={(row) => String(row.id)} dataSource={query.state.data?.records ?? []} columns={[
      { title: '批次', fixed: 'left', render: (_, row) => <div>{canViewDetails ? <Link to={`/salary/batches/${row.id}`}><strong>{row.batchName}</strong></Link> : <strong>{row.batchName}</strong>}<small className="salary-cell-note">{row.businessCode}</small></div> },
      { title: '薪资月份', dataIndex: 'salaryMonth' },
      { title: '员工范围', dataIndex: 'employeeScope', ellipsis: true },
      { title: '状态', dataIndex: 'status', render: (value) => <Tag color={batchStatusMeta[value]?.color}>{batchStatusMeta[value]?.label ?? value}</Tag> },
      { title: '应发合计', dataIndex: 'totalGrossSalary', align: 'right', render: (value) => <SensitiveAmount value={value} formatter={money} /> },
      { title: '实发合计', dataIndex: 'totalNetSalary', align: 'right', render: (value) => <SensitiveAmount value={value} formatter={money} /> },
      { title: '重试', dataIndex: 'retryCount', render: (value) => `${value ?? 0} 次` },
      { title: '操作', fixed: 'right', render: (_, row) => canViewDetails ? <Button type="link"><Link to={`/salary/batches/${row.id}`}>查看详情</Link></Button> : null },
    ]} pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }} scroll={{ x: 1150 }} /></SalaryState></section>
  </SalaryShell>
}
