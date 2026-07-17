import { useEffect, useMemo, useState } from 'react'
import { Alert, Button, Card, DatePicker, Empty, Segmented, Select, Space, Statistic, Table, Tag } from 'antd'
import { BarChartOutlined, DownloadOutlined, EyeOutlined, ReloadOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { useSearchParams } from 'react-router-dom'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main2.svg?react'
import { useAuthStore } from '../../auth/store'
import { ReportState } from '../components/ReportState'
import { QualityBanner } from '../components/QualityBanner'
import { DynamicReportTable } from '../components/DynamicReportTable'
import { TrendChart } from '../components/TrendChart'
import { QualityDrawer } from '../components/QualityDrawer'
import { ExportDrawer } from '../components/ExportDrawer'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import { reportApi } from '../api/reportApi'
import { useReportQuery } from '../hooks/useReportQuery'
import type { DepartmentRow, HrDashboardData, Identifier, QualityResponse, ReportTableData, ReportView } from '../types/report'
import '../styles/report.css'
import { AmountPrivacyProvider, AmountPrivacyToggle, SensitiveAmount, useAmountPrivacy } from '../components/AmountPrivacy'

const views: Array<{ value: ReportView; label: string; permission: string }> = [
  { value: 'hr', label: 'HR 概览', permission: 'report:hr:view' },
  { value: 'department', label: '部门看板', permission: 'report:dept:view' },
  { value: 'attendance', label: '考勤报表', permission: 'report:attendance:export' },
  { value: 'salary', label: '薪资成本', permission: 'report:salary:export' },
  { value: 'decision', label: '决策看板', permission: 'report:decision:view' },
]
const metricLabels: Record<string, string> = {
  ACTIVE_EMPLOYEE_COUNT: '在职人数',
  PROBATION_COUNT: '试用期员工',
  NEW_EMPLOYEE_COUNT: '本月入职',
  LEAVE_EMPLOYEE_COUNT: '本月离职',
  PENDING_APPROVAL_COUNT: '待审批事项',
  ATTENDANCE_ANOMALY_COUNT: '考勤异常人数',
}
const money = (value?: number | null) => value == null ? '--' : new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY' }).format(value)
const percentage = (value?: number | null) => value == null ? '--' : new Intl.NumberFormat('zh-CN', { style: 'percent', maximumFractionDigits: 2 }).format(value)

function HrView({ month }: { month: string }) {
  const query = useReportQuery((signal) => reportApi.hr(month, signal), [month])
  const response = query.state.data
  return <ReportState status={query.state.status} message={query.state.message} onRetry={query.retry}>{response && <><QualityBanner response={response} />{response.data ? <section className="report-metric-grid">{Object.entries((response.data as HrDashboardData).metrics).map(([key, value]) => <Card key={key} bordered={false}><span>{metricLabels[key] ?? '其他指标'}</span><Statistic value={value} suffix={key.endsWith('_RATE') ? '%' : undefined} /></Card>)}</section> : <InvalidData response={response} />}</>}</ReportState>
}

function InvalidData<T>({ response }: { response: QualityResponse<T> }) {
  const scopeMissing = response.qualityMessage?.includes('授权部门范围')
  if (scopeMissing) return <div className="report-invalid"><Alert showIcon type="warning" message="授权部门范围尚未就绪" description="当前账号已进入报表模块，但组织数据范围尚未返回可统计部门。系统未读取全公司数据，也不会用模拟指标补齐。" /></div>
  return <div className="report-invalid"><FloworaEmptyState title="报表暂不可用" description={response.qualityMessage || '当前报表数据不可信，未返回聚合结果'} /></div>
}

function DepartmentTable({ rows }: { rows: DepartmentRow[] }) {
  return <Table<DepartmentRow> rowKey={(row) => String(row.departmentId)} dataSource={rows} columns={[{ title: '部门 ID', dataIndex: 'departmentId', fixed: 'left', render: (value) => String(value) }, { title: '员工数', dataIndex: 'employeeCount' }, { title: '出勤率', dataIndex: 'attendanceRate', render: (value) => percentage(value) }, { title: '迟到/早退', render: (_, row) => `${row.lateCount ?? 0} / ${row.earlyLeaveCount ?? 0}` }, { title: '请假人数', dataIndex: 'leaveRequestEmployeeCount' }, { title: '旷工天数', dataIndex: 'absenceDays' }, { title: '加班小时', dataIndex: 'overtimeHours' }, { title: '实际成本', dataIndex: 'salaryCost', align: 'right', render: (value) => <SensitiveAmount value={value} formatter={money} /> }, { title: '人均薪资', dataIndex: 'averageSalary', align: 'right', render: (value) => <SensitiveAmount value={value} formatter={money} /> }, { title: '质量', dataIndex: 'qualityStatus', render: (value) => <Tag color={value === 'VALID' ? 'success' : value === 'INVALID' ? 'error' : 'warning'}>{value}</Tag> }]} pagination={{ pageSize: 20 }} scroll={{ x: 1200 }} />
}

function DepartmentView({ month }: { month: string }) {
  const query = useReportQuery((signal) => reportApi.department(month, signal), [month])
  const response = query.state.data
  return <ReportState status={query.state.status} message={query.state.message} onRetry={query.retry}>{response && <><QualityBanner response={response} />{response.data?.length ? <DepartmentTable rows={response.data} /> : <InvalidData response={response} />}</>}</ReportState>
}

function AttendanceView({ month }: { month: string }) {
  const [page, setPage] = useState(1)
  const query = useReportQuery((signal) => reportApi.attendance({ month, page, size: 20 }, signal), [month, page])
  const response = query.state.data
  return <ReportState status={query.state.status} message={query.state.message} onRetry={query.retry}>{response && <><QualityBanner response={response} />{response.data ? <DynamicReportTable value={response.data} page={page} onPageChange={setPage} /> : <InvalidData response={response} />}</>}</ReportState>
}

function SalaryView({ month, caliber }: { month: string; caliber: string }) {
  const [page, setPage] = useState(1)
  const query = useReportQuery((signal) => reportApi.salaryCost({ month, caliber, page, size: 20 }, signal), [month, caliber, page])
  const response = query.state.data
  return <ReportState status={query.state.status} message={query.state.message} onRetry={query.retry}>{response && <><QualityBanner response={response} />{response.data ? <DynamicReportTable value={response.data as ReportTableData} page={page} onPageChange={setPage} /> : <InvalidData response={response} />}</>}</ReportState>
}

function DecisionView({ month }: { month: string }) {
  const { revealed } = useAmountPrivacy()
  const query = useReportQuery((signal) => reportApi.decision(month, signal), [month])
  const response = query.state.data
  return <ReportState status={query.state.status} message={query.state.message} onRetry={query.retry}>{response && <><QualityBanner response={response} />{response.data ? <><section className="report-decision-metrics"><Card bordered={false}><span>总人力成本·{response.data.costCaliber}</span><strong><SensitiveAmount value={response.data.totalLaborCost} formatter={money} /></strong></Card><Card bordered={false}><span>异常薪资批次</span><strong>{response.data.abnormalSalaryBatchCount}</strong></Card></section><section className="report-chart-grid"><Card title="薪资成本趋势" bordered={false}>{revealed ? <TrendChart data={response.data.salaryTrend} seriesName="薪资成本" valueFormatter={money} /> : <div className="report-private-chart"><EyeOutlined /><span>金额已隐藏</span><small>点击页面右上角“显示金额”查看趋势</small></div>}</Card><Card title="员工数趋势" bordered={false}><TrendChart data={response.data.employeeTrend} color="#65D6BE" seriesName="员工人数" valueFormatter={(value) => `${value} 人`} /></Card></section><Card className="report-department-costs" title="部门实际成本" bordered={false}><DepartmentTable rows={response.data.departmentCosts} /></Card></> : <InvalidData response={response} />}</>}</ReportState>
}

function ReportPageContent() {
  const [search, setSearch] = useSearchParams()
  const permissions = useAuthStore((state) => state.permissions)
  const visibleViews = useMemo(() => views.filter((item) => permissions.includes(item.permission)), [permissions])
  const rawView = search.get('view')?.toLowerCase() as ReportView | undefined
  const view = visibleViews.some((item) => item.value === rawView) ? rawView : visibleViews[0]?.value
  const month = /^\d{4}-(0[1-9]|1[0-2])$/.test(search.get('month') ?? '') ? search.get('month')! : dayjs().format('YYYY-MM')
  const caliber = search.get('caliber') === 'ESTIMATED' ? 'ESTIMATED' : 'ACTUAL'
  const taskId = search.get('taskId') ?? undefined
  const [qualityOpen, setQualityOpen] = useState(false)
  const [exportOpen, setExportOpen] = useState(Boolean(taskId))
  const canViewQuality = permissions.includes('report:data-quality:view')
  const canExport = Boolean(view && (
    (view === 'hr' && permissions.includes('report:hr:view'))
    || (view === 'attendance' && permissions.includes('report:attendance:export'))
    || (view === 'salary' && permissions.includes('report:salary:export'))
  ))
  const update = (values: Record<string, string | undefined>) => { const next = new URLSearchParams(search); Object.entries(values).forEach(([key, value]) => value ? next.set(key, value) : next.delete(key)); setSearch(next, { replace: true }) }
  useEffect(() => {
    if (!view || rawView === view) return
    const next = new URLSearchParams(search)
    next.set('view', view)
    setSearch(next, { replace: true })
  }, [rawView, search, setSearch, view])
  const content = useMemo(() => {
    if (!view) return <Alert showIcon type="warning" message="当前账号没有可用的报表视图" description="报表页签会根据认证中心下发的权限自动显示。请联系权限管理员确认报表权限。" />
    if (view === 'hr') return <HrView month={month} />
    if (view === 'department') return <DepartmentView month={month} />
    if (view === 'attendance') return <AttendanceView month={month} />
    if (view === 'salary') return <SalaryView month={month} caliber={caliber} />
    return <DecisionView month={month} />
  }, [view, month, caliber])

  const sensitiveView = view === 'department' || view === 'salary' || view === 'decision'
  return <main className="report-page"><section className="report-hero" aria-labelledby="report-title"><div className="report-hero-copy"><span>DATA INSIGHTS</span><h1 id="report-title">数据洞察</h1><p>以可信数据和权限范围为边界，查看 HR、部门、考勤、薪资与决策视图。</p>{visibleViews.length > 1 && <Segmented value={view} options={visibleViews.map(({ value, label }) => ({ value, label }))} onChange={(value) => update({ view: value as ReportView })} />}</div><div className="report-hero-actions"><Space wrap>{sensitiveView && <AmountPrivacyToggle />}{canViewQuality && <Button icon={<SafetyCertificateOutlined />} onClick={() => setQualityOpen(true)}>数据质量</Button>}{canExport && <Button type="primary" icon={<DownloadOutlined />} onClick={() => setExportOpen(true)}>导出报表</Button>}</Space></div><div className="report-hero-art" aria-hidden="true"><HeroArtwork /></div></section><section className="report-filter-bar"><Space wrap><DatePicker picker="month" allowClear={false} value={dayjs(month)} onChange={(value) => value && update({ month: value.format('YYYY-MM') })} />{view === 'salary' && <Select value={caliber} onChange={(value) => update({ caliber: value })} options={[{ value: 'ACTUAL', label: '实际口径（已实发/归档）' }, { value: 'ESTIMATED', label: '预计口径（已审批/发布）' }]} />}</Space><Tag icon={<BarChartOutlined />}>{month}{view === 'salary' ? ` · ${caliber === 'ACTUAL' ? '实际口径' : '预计口径'}` : ''}</Tag></section><section className="report-workspace-card">{content}</section>{canViewQuality && qualityOpen && <QualityDrawer month={month} onClose={() => setQualityOpen(false)} />}{view && canExport && exportOpen && <ExportDrawer view={view} month={month} caliber={caliber} taskId={taskId} onTaskIdChange={(id?: Identifier) => update({ taskId: id == null ? undefined : String(id) })} onClose={() => setExportOpen(false)} />}</main>
}

export default function ReportPage() {
  return <AmountPrivacyProvider><ReportPageContent /></AmountPrivacyProvider>
}
