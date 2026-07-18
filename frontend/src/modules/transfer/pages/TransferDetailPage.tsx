import { CheckOutlined, ReloadOutlined, SendOutlined, StopOutlined } from '@ant-design/icons'
import { Alert, Button, DatePicker, Descriptions, Form, Input, Modal, Space, Steps, Tabs, Tag, message } from 'antd'
import dayjs from 'dayjs'
import { useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { transferApi } from '../api'
import { TransferShell } from '../TransferShell'
import { TransferState } from '../TransferState'
import type { TransferAction } from '../types'
import { useTransferQuery } from '../useTransferQuery'

const actionLabels: Record<Exclude<TransferAction, 'confirm-onboard'>, string> = { submit: '提交审批', withdraw: '撤回流程', resubmit: '重新提交', urge: '催办', abandon: '标记放弃' }
const formFieldLabels: Record<string, string> = {
  id: '记录编号', processId: '流程编号', effectiveDepartmentId: '生效部门', createTime: '创建时间', updateTime: '更新时间',
  isDeleted: '删除标识', version: '版本号', employeeNo: '工号', applicantId: '发起人', attachmentIds: '附件',
  name: '姓名', gender: '性别', phone: '手机号', email: '邮箱', idCard: '身份证号', expectedHireDate: '预计入职日',
  departmentId: '部门', positionId: '职位', jobLevel: '职级', hireType: '录用类型', probationMonths: '试用期（月）',
  probationRatio: '试用期工资比例', directReportId: '直接汇报人', contractType: '合同类型', contractExpireDate: '合同到期日',
  salaryAccountId: '薪资账套', baseSalary: '基本工资', positionAllowance: '岗位津贴', performanceBase: '绩效基数',
  socialSecurityBase: '社保基数', socialSecurityRate: '社保比例', housingFundBase: '公积金基数', housingFundRate: '公积金比例',
  bankAccount: '银行卡号', bankName: '开户行', workLocation: '工作地点', employeeId: '员工', performanceEvaluation: '绩效评价',
  resultType: '转正结果', extendedProbationEnd: '延长试用期至', salaryAdjustment: '薪资调整', newBaseSalary: '转正后基本工资',
  oldDeptId: '原部门', newDeptId: '目标部门', oldPositionId: '原职位', newPositionId: '目标职位', oldJobLevel: '原职级',
  newJobLevel: '目标职级', oldReportId: '原汇报人', newReportId: '新汇报人', transferReason: '调岗原因', effectiveDate: '生效日期',
  resignDate: '离职日期', resignReason: '离职原因', resignType: '离职类型', detailReason: '详细原因', handoverPersonId: '交接人', handoverNote: '交接说明',
}
const formFieldLabel = (key: string) => formFieldLabels[key] ?? key

export default function TransferDetailPage() {
  const { processId = '' } = useParams()
  const navigate = useNavigate()
  const query = useTransferQuery((signal) => transferApi.detail(processId, signal), [processId])
  const [action, setAction] = useState<Exclude<TransferAction, 'confirm-onboard'>>()
  const [reason, setReason] = useState('')
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [actualDate, setActualDate] = useState(dayjs())
  const [approvalSubmissionError, setApprovalSubmissionError] = useState<string>()
  const detail = query.state.data
  const allowed = new Set(detail?.allowedActions ?? [])

  const execute = async () => {
    if (!detail || !action || (action === 'abandon' && !reason.trim())) return
    try {
      if (action === 'resubmit') {
        const result = await transferApi.resubmit(processId, detail.process.version, reason || undefined)
        message.success('重新提交成功')
        navigate(`/hr/flows/${result.processId}`, { replace: true })
      } else {
        await transferApi.action(processId, action, detail.process.version, reason || undefined)
        message.success(`${actionLabels[action]}成功`)
        query.retry()
      }
      setAction(undefined)
      setReason('')
    } catch (error) { const errorMessage = error instanceof Error ? error.message : 'Operation failed'; if (action === 'submit' || action === 'resubmit') setApprovalSubmissionError(errorMessage); message.error(errorMessage) }
  }
  const confirm = async () => {
    if (!detail) return
    try { const result = await transferApi.confirmOnboard(processId, actualDate.format('YYYY-MM-DD'), detail.process.version); message.success(result.message || '已确认到岗'); setConfirmOpen(false); query.retry() } catch (error) { message.error(error instanceof Error ? error.message : 'Confirmation failed') }
  }

  return <TransferShell title="流程详情" description="可执行操作由服务端根据流程状态、发起人和当前权限返回。" extra={<Button icon={<ReloadOutlined />} onClick={query.retry}>刷新</Button>}><section className="transfer-workspace"><TransferState status={query.state.status} message={query.state.message} onRetry={query.retry}>{detail && <><div className="transfer-detail-head"><Descriptions size="small" column={{ xs: 1, sm: 2, lg: 4 }} items={[{ key: 'no', label: '流程单号', children: detail.process.processNo }, { key: 'type', label: '流程类型', children: detail.process.transferType }, { key: 'status', label: '状态', children: <Tag>{detail.process.statusDesc}</Tag> }, { key: 'effect', label: '生效状态', children: detail.process.effectStatus ?? '--' }]} /><Space wrap>{allowed.has('submit') && <Button icon={<SendOutlined />} onClick={() => setAction('submit')}>提交审批</Button>}{allowed.has('withdraw') && <Button icon={<StopOutlined />} onClick={() => setAction('withdraw')}>撤回</Button>}{allowed.has('resubmit') && <Button onClick={() => setAction('resubmit')}>重提</Button>}{allowed.has('urge') && <Button onClick={() => setAction('urge')}>催办</Button>}{allowed.has('abandon') && <Button danger onClick={() => setAction('abandon')}>放弃</Button>}{allowed.has('confirm-onboard') && <Button type="primary" icon={<CheckOutlined />} onClick={() => setConfirmOpen(true)}>确认到岗</Button>}</Space></div>{approvalSubmissionError && <Alert type="warning" showIcon message="审批提交失败" description={approvalSubmissionError} />} {detail.process.effectErrorMessage && <Alert type="warning" showIcon message="生效处理异常" description={detail.process.effectErrorMessage} />}<Tabs items={[{ key: 'form', label: '流程信息', children: <Descriptions bordered size="small" column={1} items={Object.entries(detail.form).map(([key, value]) => ({ key, label: formFieldLabel(key), children: typeof value === 'object' ? JSON.stringify(value) : String(value ?? '--') }))} /> }, { key: 'timeline', label: '审批时间线', children: <Steps direction="vertical" current={detail.timeline.length} items={detail.timeline.map((item) => ({ title: item.nodeName, description: `${item.approverName ?? '待处理'} · ${item.status}${item.comment ? ` · ${item.comment}` : ''}`, subTitle: item.actionTime ?? undefined }))} /> }]} /></>}</TransferState></section><Modal title={action ? actionLabels[action] : ''} open={Boolean(action)} onCancel={() => setAction(undefined)} onOk={execute} okButtonProps={{ disabled: action === 'abandon' && !reason.trim() }} okText="确认操作"><Input.TextArea value={reason} onChange={(event) => setReason(event.target.value)} rows={4} maxLength={256} placeholder={action === 'abandon' ? '放弃原因（必填）' : '操作原因（如后端规则要求）'} /></Modal><Modal title="确认员工到岗" open={confirmOpen} onCancel={() => setConfirmOpen(false)} onOk={confirm}><Form layout="vertical"><Form.Item label="实际到岗日期" required><DatePicker value={actualDate} onChange={(value) => setActualDate(value ?? dayjs())} /></Form.Item></Form></Modal><Button type="link" onClick={() => navigate('/hr/flows')}>返回流程列表</Button></TransferShell>
}
