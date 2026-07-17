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

  return <TransferShell title="流程详情" description="可执行操作由服务端根据流程状态、发起人和当前权限返回。" extra={<Button icon={<ReloadOutlined />} onClick={query.retry}>刷新</Button>}><section className="transfer-workspace"><TransferState status={query.state.status} message={query.state.message} onRetry={query.retry}>{detail && <><div className="transfer-detail-head"><Descriptions size="small" column={{ xs: 1, sm: 2, lg: 4 }} items={[{ key: 'no', label: '流程单号', children: detail.process.processNo }, { key: 'type', label: '流程类型', children: detail.process.transferType }, { key: 'status', label: '状态', children: <Tag>{detail.process.statusDesc}</Tag> }, { key: 'effect', label: '生效状态', children: detail.process.effectStatus ?? '--' }]} /><Space wrap>{allowed.has('submit') && <Button icon={<SendOutlined />} onClick={() => setAction('submit')}>提交审批</Button>}{allowed.has('withdraw') && <Button icon={<StopOutlined />} onClick={() => setAction('withdraw')}>撤回</Button>}{allowed.has('resubmit') && <Button onClick={() => setAction('resubmit')}>重提</Button>}{allowed.has('urge') && <Button onClick={() => setAction('urge')}>催办</Button>}{allowed.has('abandon') && <Button danger onClick={() => setAction('abandon')}>放弃</Button>}{allowed.has('confirm-onboard') && <Button type="primary" icon={<CheckOutlined />} onClick={() => setConfirmOpen(true)}>确认到岗</Button>}</Space></div>{approvalSubmissionError && <Alert type="warning" showIcon message="审批提交失败" description={approvalSubmissionError} />} {detail.process.effectErrorMessage && <Alert type="warning" showIcon message="生效处理异常" description={detail.process.effectErrorMessage} />}<Tabs items={[{ key: 'form', label: '流程信息', children: <Descriptions bordered size="small" column={1} items={Object.entries(detail.form).map(([key, value]) => ({ key, label: key, children: typeof value === 'object' ? JSON.stringify(value) : String(value ?? '--') }))} /> }, { key: 'timeline', label: '审批时间线', children: <Steps direction="vertical" current={detail.timeline.length} items={detail.timeline.map((item) => ({ title: item.nodeName, description: `${item.approverName ?? '待处理'} · ${item.status}${item.comment ? ` · ${item.comment}` : ''}`, subTitle: item.actionTime ?? undefined }))} /> }]} /></>}</TransferState></section><Modal title={action ? actionLabels[action] : ''} open={Boolean(action)} onCancel={() => setAction(undefined)} onOk={execute} okButtonProps={{ disabled: action === 'abandon' && !reason.trim() }} okText="确认操作"><Input.TextArea value={reason} onChange={(event) => setReason(event.target.value)} rows={4} maxLength={256} placeholder={action === 'abandon' ? '放弃原因（必填）' : '操作原因（如后端规则要求）'} /></Modal><Modal title="确认员工到岗" open={confirmOpen} onCancel={() => setConfirmOpen(false)} onOk={confirm}><Form layout="vertical"><Form.Item label="实际到岗日期" required><DatePicker value={actualDate} onChange={(value) => setActualDate(value ?? dayjs())} /></Form.Item></Form></Modal><Button type="link" onClick={() => navigate('/hr/flows')}>返回流程列表</Button></TransferShell>
}
