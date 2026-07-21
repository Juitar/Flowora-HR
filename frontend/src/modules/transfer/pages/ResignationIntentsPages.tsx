import { CheckOutlined, CloseOutlined, PlusOutlined } from '@ant-design/icons'
import { Button, DatePicker, Drawer, Form, Input, Modal, Select, Space, Table, Tag, message } from 'antd'
import dayjs from 'dayjs'
import { useEffect, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { transferApi } from '../api'
import { ResignationHandoverSelect } from '../components/ReferenceSelects'
import { formatDisplayDate } from '../transferDisplay'
import { TransferShell } from '../TransferShell'
import { TransferState } from '../TransferState'
import { useTransferQuery } from '../useTransferQuery'
import type { ResignationIntent } from '../types'

const RESIGNATION_REASON_OPTIONS = [
  { value: 'PERSONAL_DEVELOPMENT', label: '个人发展' },
  { value: 'COMPENSATION_BENEFITS', label: '薪酬福利' },
  { value: 'WORK_ENVIRONMENT', label: '工作环境' },
  { value: 'FAMILY', label: '家庭因素' },
  { value: 'HEALTH', label: '健康原因' },
  { value: 'OTHER', label: '其他' },
]

const resignationReasonLabel = (value: string) => RESIGNATION_REASON_OPTIONS.find(option => option.value === value)?.label ?? value

export function MyResignationIntentsPage() {
  const [page, setPage] = useState(1); const query = useTransferQuery(signal => transferApi.myIntents(page, signal), [page]); const [open, setOpen] = useState(false); const [form] = Form.useForm()
  useEffect(() => { const refresh = () => { if (document.visibilityState === 'visible') query.retry() }; const timer = window.setInterval(refresh, 30_000); document.addEventListener('visibilitychange', refresh); return () => { window.clearInterval(timer); document.removeEventListener('visibilitychange', refresh) } }, [query.retry])
  const submit = async () => { try { const values = await form.validateFields(); await transferApi.createIntent({ ...values, expectedResignDate: values.expectedResignDate?.format('YYYY-MM-DD') }); message.success('离职意向已提交，等待 HR 处理'); setOpen(false); query.retry() } catch (error) { message.error(error instanceof Error ? error.message : '提交失败') } }
  return <IntentTable title="我的离职意向" description="仅展示和处理当前登录员工本人的离职意向。" query={query} page={page} setPage={setPage} showNavigation={false} extra={<Button type="primary" icon={<PlusOutlined />} onClick={() => { form.resetFields(); setOpen(true) }}>提交意向</Button>} actions={row => row.status === 0 ? <Button type="link" danger onClick={async () => { try { await transferApi.cancelIntent(row.intentId, row.version); message.success('意向已撤销'); query.retry() } catch (error) { message.error(error instanceof Error ? error.message : '撤销失败') } }}>撤销</Button> : null}><Drawer title="提交离职意向" width={520} open={open} onClose={() => setOpen(false)} extra={<Button type="primary" onClick={submit}>提交</Button>}><Form form={form} layout="vertical"><Form.Item name="expectedResignDate" label="期望离职日"><DatePicker disabledDate={(date) => date.isBefore(dayjs().startOf('day'))} /></Form.Item><Form.Item name="reasonType" label="离职原因" rules={[{ required: true, message: '请选择离职原因' }]}><Select placeholder="请选择离职原因" options={RESIGNATION_REASON_OPTIONS} /></Form.Item><Form.Item name="reasonDetail" label="原因说明"><Input.TextArea rows={4} /></Form.Item><Form.Item name="contactPhone" label="联系手机"><Input /></Form.Item></Form></Drawer></IntentTable>
}

export function PendingResignationIntentsPage() {
  const [page, setPage] = useState(1); const query = useTransferQuery(signal => transferApi.pendingIntents(page, signal), [page]); const [target, setTarget] = useState<ResignationIntent>(); const [mode, setMode] = useState<'reject' | 'convert'>(); const [form] = Form.useForm(); const navigate = useNavigate()
  const submit = async () => { if (!target || !mode) return; try { const values = await form.validateFields(); if (mode === 'reject') await transferApi.rejectIntent(target.intentId, target.version, values.hrRemark); else { const result = await transferApi.convertIntent(target.intentId, { ...values, resignDate: values.resignDate?.format('YYYY-MM-DD'), version: target.version }); navigate(`/hr/flows/${result.processId}`) }; message.success(mode === 'reject' ? '意向已驳回' : '已转换为正式离职流程'); setTarget(undefined); setMode(undefined); query.retry() } catch (error) { message.error(error instanceof Error ? error.message : '处理失败') } }
  return <IntentTable title="待处理离职意向" description="HR 可驳回意向或将其转换为正式流程。" query={query} page={page} setPage={setPage} showEmployee actions={row => <Space><Button type="link" icon={<CloseOutlined />} onClick={() => { setTarget(row); setMode('reject'); form.resetFields() }}>驳回</Button><Button type="link" icon={<CheckOutlined />} onClick={() => { setTarget(row); setMode('convert'); form.resetFields() }}>转正式离职</Button></Space>}><Modal title={mode === 'reject' ? '驳回离职意向' : '转换正式离职'} open={Boolean(target)} onCancel={() => { setTarget(undefined); setMode(undefined) }} onOk={submit}>{mode === 'reject' ? <Form form={form} layout="vertical"><Form.Item name="hrRemark" label="HR 处理说明" rules={[{ required: true }]}><Input.TextArea rows={4} /></Form.Item></Form> : <Form form={form} layout="vertical"><Form.Item name="resignDate" label="离职日期" rules={[{ required: true }]}><DatePicker disabledDate={(date) => date.isBefore(dayjs().startOf('day'))} /></Form.Item><Form.Item name="resignType" label="离职类型" rules={[{ required: true }]}><Select options={[{ value: 'VOLUNTARY', label: '主动离职' }, { value: 'INVOLUNTARY', label: '非自愿离职' }]} /></Form.Item><Form.Item name="resignReason" label="离职原因" rules={[{ required: true }]}><Input maxLength={64} /></Form.Item><Form.Item name="handoverPersonId" label="交接人" rules={[{ required: true }]}><ResignationHandoverSelect employeeId={target?.employeeId} /></Form.Item><Form.Item name="hrRemark" label="HR 备注"><Input.TextArea rows={3} /></Form.Item></Form>}</Modal></IntentTable>
}

function IntentTable({ title, description, query, page, setPage, extra, actions, children, showNavigation = true, showEmployee = false }: { title: string; description: string; query: ReturnType<typeof useTransferQuery<import('../types').PageResult<ResignationIntent>>>; page: number; setPage: (page: number) => void; extra?: ReactNode; actions: (row: ResignationIntent) => ReactNode; children?: ReactNode; showNavigation?: boolean; showEmployee?: boolean }) {
  const columns = [{ title: '意向单号', dataIndex: 'intentNo' }, ...(showEmployee ? [{ title: '离职员工', render: (_: unknown, row: ResignationIntent) => row.employeeName ? `${row.employeeName}${row.employeeNo ? ` · ${row.employeeNo}` : ''}` : row.employeeNo ?? '--' }] : []), { title: '离职原因', dataIndex: 'reasonType', render: (value: string, row: ResignationIntent) => <Space direction="vertical" size={0}><span>{resignationReasonLabel(value)}</span>{row.reasonDetail ? <span>{row.reasonDetail}</span> : null}</Space> }, { title: '期望离职日', dataIndex: 'expectedResignDate', render: (value: string | null | undefined) => value ? formatDisplayDate(value) : '未填写' }, { title: '状态', dataIndex: 'statusDesc', render: (value: string) => <Tag>{value}</Tag> }, { title: '关联流程', dataIndex: 'relatedProcessId', render: (value: string | null | undefined) => value ?? '待 HR 处理' }, { title: '操作', render: (_: unknown, row: ResignationIntent) => actions(row) }]
  return <TransferShell title={title} description={description} extra={extra} showNavigation={showNavigation}><section className="transfer-workspace"><TransferState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<ResignationIntent> rowKey="intentId" dataSource={query.state.data?.records ?? []} pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }} columns={columns} /></TransferState></section>{children}</TransferShell>
}
