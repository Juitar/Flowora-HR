import { CheckCircleOutlined, CloseCircleOutlined, InboxOutlined, NotificationOutlined } from '@ant-design/icons'
import { Alert, Button, Input, Modal, Upload, Typography } from 'antd'
import { useEffect, useState } from 'react'
import type { ProcessDetail } from '../types'
import { approverFieldLabel, approverNames } from '../approverDisplay'

export type ApprovalAction = 'APPROVE' | 'REJECT' | 'CANCEL' | 'URGE'

interface ApprovalActionModalProps {
  action: ApprovalAction | null
  detail: ProcessDetail | null
  loading: boolean
  onCancel: () => void
  onConfirm: (comment: string) => Promise<void>
}

const actionMeta = {
  APPROVE: { title: '审批通过', confirm: '确认通过', icon: <CheckCircleOutlined />, tone: 'approve' },
  REJECT: { title: '审批驳回', confirm: '确认驳回', icon: <CloseCircleOutlined />, tone: 'reject' },
  CANCEL: { title: '撤回申请', confirm: '确认撤回', icon: <CloseCircleOutlined />, tone: 'cancel' },
  URGE: { title: '催办确认', confirm: '确认催办', icon: <NotificationOutlined />, tone: 'urge' },
} as const

export function ApprovalActionModal({ action, detail, loading, onCancel, onConfirm }: ApprovalActionModalProps) {
  const [comment, setComment] = useState('')

  useEffect(() => {
    if (action) setComment('')
  }, [action])

  if (!action) return null
  const meta = actionMeta[action]
  const urgePolicy = detail?.currentTask?.urgePolicy
  const invalid = action === 'REJECT' && !comment.trim()

  return <Modal
    className={`approval-action-modal approval-action-modal--${meta.tone}`}
    open
    title={<div className="approval-modal-title"><span>{meta.icon}</span><div>{meta.title}<small>{detail?.title}</small></div></div>}
    onCancel={onCancel}
    footer={[
      <Button key="cancel" onClick={onCancel}>取消</Button>,
      <Button key="confirm" className={`approval-confirm-${meta.tone}`}
        type={action === 'URGE' ? 'primary' : 'default'} loading={loading}
        disabled={invalid} onClick={() => void onConfirm(comment.trim())}>{meta.confirm}</Button>,
    ]}
    width={520}
    destroyOnClose
  >
    {action === 'REJECT' && <Alert className="approval-action-alert" type="error" showIcon
      message="驳回后流程将结束，请确认业务信息并填写明确的驳回原因。" />}

    {action === 'URGE' ? <div className="urge-confirm-grid">
      <div><span>审批单号</span><strong>{detail?.businessKey || '-'}</strong></div>
      <div><span>{approverFieldLabel(detail?.currentApproval)}</span><strong>{approverNames(detail?.currentApproval)}</strong></div>
      <div><span>最近催办时间</span><strong>{urgePolicy?.lastUrgedAt ? new Date(urgePolicy.lastUrgedAt).toLocaleString('zh-CN', { hour12: false }) : '尚未催办'}</strong></div>
      <div><span>剩余催办次数</span><strong>{urgePolicy ? Math.max(0, urgePolicy.maxTimes - urgePolicy.usedTimes) : '-'}</strong></div>
    </div> : <div className="approval-modal-field">
      <label htmlFor="approval-comment">{action === 'REJECT' ? '驳回原因' : action === 'APPROVE' ? '审批意见' : '撤回原因'}</label>
      <Input.TextArea id="approval-comment" autoFocus rows={4} value={comment} maxLength={500} showCount
        placeholder={action === 'REJECT' ? '请填写具体原因，便于申请人修改后重新提交' : '请输入处理意见（选填）'}
        onChange={(event) => setComment(event.target.value)} />
    </div>}

    {action === 'URGE' && <div className="approval-modal-field">
      <label htmlFor="urge-comment">催办备注</label>
      <Input.TextArea id="urge-comment" rows={3} value={comment} maxLength={500}
        placeholder="可补充需要当前审批人关注的信息"
        onChange={(event) => setComment(event.target.value)} />
    </div>}

    {(action === 'APPROVE' || action === 'REJECT') && <div className="approval-modal-field">
      <label>补充附件</label>
      <Upload.Dragger disabled showUploadList={false} className="approval-upload-placeholder">
        <p className="ant-upload-drag-icon"><InboxOutlined /></p>
        <Typography.Text>附件上传能力待接口接入</Typography.Text>
        <Typography.Paragraph type="secondary">当前操作仅提交审批意见</Typography.Paragraph>
      </Upload.Dragger>
    </div>}
  </Modal>
}
