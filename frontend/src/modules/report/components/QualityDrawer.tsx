import { useState } from 'react'
import { Alert, Button, Drawer, Empty, Input, message, Modal, Select, Space, Table, Tag } from 'antd'
import { ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { ReportState } from './ReportState'
import { reportApi, ReportApiError } from '../api/reportApi'
import { useReportQuery } from '../hooks/useReportQuery'
import type { QualityIssue } from '../types/report'
import emptyNoRecords from '../../../assets/illustrations/empties/empty-no-records.svg?url'

const domainLabels: Record<string, string> = { ATTENDANCE: '考勤', SALARY: '薪资', EMPLOYEE: '员工', ORGANIZATION: '组织', REPORT: '报表' }
const statusLabels: Record<string, string> = { OPEN: '待处理', IGNORED: '已忽略', RESOLVED: '已解决' }
const ruleGuides: Record<string, { name: string; impact: string; action: string }> = {
  REQUIRED_ASSOCIATION: { name: '必要关联缺失', impact: '该来源不能进入可信统计或导出。', action: '补齐员工、部门、月份或来源关联后重新生成数据。' },
  NEGATIVE_VALUE: { name: '数值小于零', impact: '汇总指标可能失真，相关导出会被阻断。', action: '检查来源数据和计算过程，修正后重新执行质量检测。' },
  ATTENDANCE_RATE_OUT_OF_RANGE: { name: '出勤率越界', impact: '部门出勤指标不可作为决策依据。', action: '核对应出勤、实际出勤和零分母处理。' },
  DUPLICATE_SOURCE: { name: '来源重复', impact: '同一业务数据可能被重复计入。', action: '清理重复来源并保留唯一有效记录。' },
  SOURCE_MONTH_MISMATCH: { name: '来源月份不一致', impact: '当前月份统计混入其他月份数据。', action: '修正来源月份或重新生成对应月份数据。' },
  SOURCE_STATUS_INVALID: { name: '来源状态不合格', impact: '未确认或未实发数据不能进入当前统计口径。', action: '完成业务复核或选择匹配的预计/实际口径。' },
  RECONCILIATION_MISMATCH: { name: '汇总对账不一致', impact: '展示汇总与合格来源明细不一致。', action: '重新聚合并核对来源是否完整、是否重复。' },
  TRUSTED_SNAPSHOT_MISSING: { name: '可信快照缺失', impact: '概览无法证明数据完整性。', action: '等待依赖模块产出可信快照后重新预计算。' },
  ATT_MONTHLY_SUMMARY_MISSING: { name: '考勤月报缺失', impact: '对应员工无法进入考勤报表或导出。', action: '生成并确认该员工当月考勤月报。' },
}

function guide(code: string) {
  return ruleGuides[code] ?? { name: code, impact: '该问题可能影响当前统计或导出的可信度。', action: '根据问题描述核对来源数据，修正后重新检测。' }
}

export function QualityDrawer({ month, onClose }: { month: string; onClose: () => void }) {
  const [page, setPage] = useState(1)
  const [domain, setDomain] = useState<string>()
  const [status, setStatus] = useState<string>()
  const [ignoring, setIgnoring] = useState<QualityIssue>()
  const [reason, setReason] = useState('')
  const [saving, setSaving] = useState(false)
  const query = useReportQuery((signal) => reportApi.quality({ month, domain, status, page, size: 20 }, signal), [month, domain, status, page])
  const ignore = async () => {
    if (!ignoring || !reason.trim()) { message.error('请填写忽略原因'); return }
    setSaving(true)
    try { await reportApi.ignoreIssue(ignoring.id, reason.trim()); message.success('质量问题已忽略'); setIgnoring(undefined); setReason(''); query.retry() }
    catch (error) { message.error(error instanceof ReportApiError ? error.message : '操作失败') }
    finally { setSaving(false) }
  }
  return <><Drawer title="数据质量问题" width="min(980px, 94vw)" open onClose={onClose} extra={<Button icon={<ReloadOutlined />} onClick={query.retry} />}><Alert showIcon type="info" message="数据质量用于判断报表是否可信" description="展开每一行可查看影响范围与处理建议。忽略只表示接受当前风险并保留原因，不会修复来源数据，也不会把不合格数据变成合格数据。" /><div className="report-drawer-filter"><Space wrap><Select allowClear placeholder="数据域" value={domain} onChange={(value) => { setDomain(value); setPage(1) }} options={['ATTENDANCE', 'SALARY', 'EMPLOYEE', 'ORGANIZATION'].map((value) => ({ value, label: domainLabels[value] }))} /><Select allowClear placeholder="问题状态" value={status} onChange={(value) => { setStatus(value); setPage(1) }} options={['OPEN', 'IGNORED', 'RESOLVED'].map((value) => ({ value, label: statusLabels[value] }))} /></Space></div>{query.state.status === 'empty' ? <Empty image={<img src={emptyNoRecords} alt="" />} description="当前月份暂无已记录的数据质量问题；交互查询中的临时异常不会自动写入此列表" /> : <ReportState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<QualityIssue> rowKey={(row) => String(row.id)} dataSource={query.state.data?.records ?? []} columns={[{ title: '严重性', dataIndex: 'severity', render: (value) => <Tag color={value === 'ERROR' ? 'error' : 'warning'}>{value === 'ERROR' ? '错误' : '警告'}</Tag> }, { title: '数据域', dataIndex: 'dataDomain', render: (value) => domainLabels[value] ?? value }, { title: '规则', dataIndex: 'ruleCode', render: (value) => guide(value).name }, { title: '问题', dataIndex: 'message', ellipsis: true }, { title: '状态', dataIndex: 'status', render: (value) => <Tag>{statusLabels[value] ?? value}</Tag> }, { title: '发现时间', dataIndex: 'detectedTime', render: (value) => dayjs(value).format('MM-DD HH:mm') }, { title: '操作', render: (_, row) => row.status === 'OPEN' ? <Button type="link" onClick={() => setIgnoring(row)}>忽略</Button> : '--' }]} expandable={{ expandedRowRender: (row) => <div className="report-quality-guide"><p><strong>影响范围：</strong>{guide(row.ruleCode).impact}</p><p><strong>处理建议：</strong>{guide(row.ruleCode).action}</p>{row.ignoreReason && <p><strong>忽略原因：</strong>{row.ignoreReason}</p>}</div> }} pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }} scroll={{ x: 950 }} /></ReportState>}</Drawer><Modal title="忽略数据质量问题" open={Boolean(ignoring)} onCancel={() => { setIgnoring(undefined); setReason('') }} onOk={ignore} confirmLoading={saving} okText="确认忽略"><Alert showIcon type="warning" message="忽略不等于修复" description="该操作只记录风险接受原因，来源数据和检测结果不会因此变为正确。" /><p>{ignoring?.message}</p><Input.TextArea rows={4} maxLength={500} showCount placeholder="请填写忽略原因，用于数据治理追溯" value={reason} onChange={(event) => setReason(event.target.value)} /></Modal></>
}
