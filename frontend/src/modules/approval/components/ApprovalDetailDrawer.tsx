import { CheckCircleFilled, ClockCircleFilled, CloseCircleFilled, FileTextOutlined, PaperClipOutlined, UserOutlined } from '@ant-design/icons'
import { Avatar, Button, Drawer, Skeleton, Space, Tag, Timeline, Typography } from 'antd'
import type { ProcessDefinition, ProcessDetail } from '../types'
import type { ApprovalAction } from './ApprovalActionModal'
import { AttachmentList } from '../../../shared/files/AttachmentList'
import { useAuthStore } from '../../auth/store'
import { FloworaEmptyState } from '../../../shared/components/FloworaEmptyState'
import { approverFieldLabel, approverSummary, approverTimelineSummary } from '../approverDisplay'
import { isActiveApprovalTask, terminalProcessLabel } from '../approvalFlowDisplay'

interface ApprovalDetailDrawerProps {
  detail: ProcessDetail | null
  loading: boolean
  actionLoading: boolean
  definitions: ProcessDefinition[]
  onClose: () => void
  onAction: (action: ApprovalAction) => void
}

const statusLabel: Record<string, string> = {
  RUNNING: '审批中', PENDING: '待处理', APPROVED: '已通过', REJECTED: '已驳回',
  CANCELLED: '已撤回', TERMINATED: '已终止', ESCALATED: '已升级',
}
const actionLabel: Record<string, string> = {
  SUBMIT: '发起申请', APPROVE: '审批通过', REJECT: '审批驳回', CANCEL: '撤回申请',
  URGE: '催办提醒', ESCALATE: '超时升级',
}

function formatTime(value?: string) {
  return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '-'
}

export function ApprovalDetailDrawer({ detail, loading, actionLoading, definitions, onClose, onAction }: ApprovalDetailDrawerProps) {
  const permissions = useAuthStore((state) => state.permissions)
  const canListAttachments = permissions.includes('file:download')
  const canPreviewAttachments = permissions.includes('file:preview')
  const definition = detail ? definitions.find((item) => item.processType === detail.processType) : undefined
  const completedNodes = new Set(detail?.history.filter((item) => item.action === 'APPROVE').map((item) => item.taskId) ?? [])
  const activeTask = detail && isActiveApprovalTask(detail.status, detail.currentTask?.status) ? detail.currentTask : undefined
  const terminalLabel = detail ? terminalProcessLabel(detail.status) : undefined

  return <Drawer className="approval-detail-drawer" width={880} title={null}
    open={Boolean(detail) || loading} onClose={onClose} destroyOnClose>
    {loading && !detail ? <Skeleton active paragraph={{ rows: 12 }} /> : detail ? <div className="approval-detail">
      <header className="approval-detail-hero">
        <div className="approval-detail-heading">
          <span className="approval-detail-icon"><FileTextOutlined /></span>
          <div>
            <Typography.Text>审批详情</Typography.Text>
            <Typography.Title level={3}>{detail.title}</Typography.Title>
            <span className="approval-business-no">业务编号 · {detail.businessKey}</span>
          </div>
        </div>
        <Tag className={`approval-status approval-status--${detail.status.toLowerCase()}`}>{statusLabel[detail.status] || detail.status}</Tag>
        <div className="approval-applicant-card">
          <Avatar icon={<UserOutlined />} />
          <div><span>申请人</span><strong>{detail.applicantSummary}</strong></div>
          <div><span>当前节点</span><strong>{activeTask?.nodeName || '流程已结束'}</strong></div>
          <div><span>{approverFieldLabel(detail.currentApproval)}</span>
            <strong title={approverSummary(detail.currentApproval)}>{approverSummary(detail.currentApproval)}</strong></div>
          <div><span>提交时间</span><strong>{formatTime(detail.submittedAt)}</strong></div>
        </div>
      </header>

      <div className="approval-detail-layout">
        <section className="approval-detail-section approval-business-detail">
          <div className="approval-section-title"><div><span>BUSINESS DETAIL</span><h3>业务详情</h3></div></div>
          <dl>
            <div><dt>申请类型</dt><dd>{definition?.displayName || detail.processType}</dd></div>
            <div><dt>申请原因 / 摘要</dt><dd>{detail.businessSummary || '未提供业务摘要'}</dd></div>
            <div><dt>当前节点</dt><dd>{activeTask?.nodeName || '-'}</dd></div>
            <div><dt>{approverFieldLabel(detail.currentApproval)}</dt><dd>{approverSummary(detail.currentApproval)}</dd></div>
            <div><dt>流程状态</dt><dd>{statusLabel[detail.status] || detail.status}</dd></div>
            <div><dt>完成时间</dt><dd>{formatTime(detail.completedAt)}</dd></div>
            <div><dt>备注</dt><dd>{detail.history.find((item) => item.action === 'SUBMIT')?.comment || '无'}</dd></div>
          </dl>
          <div className="approval-attachment-empty">
            <PaperClipOutlined />
            <div>
              <strong>附件</strong>
              {canListAttachments
                ? <AttachmentList scope={{ businessType: 'PROCESS_INSTANCE', businessId: detail.instanceId }}
                    allowPreview={canPreviewAttachments} allowDownload />
                : <span>当前账号没有附件查看权限</span>}
            </div>
          </div>
        </section>

        <aside className="approval-detail-section approval-process-panel">
          <div className="approval-section-title"><div><span>PROCESS TIMELINE</span><h3>审批流程</h3></div></div>
          {definition ? <div className="approval-node-timeline">
            <div className="approval-node approval-node--done"><i><CheckCircleFilled /></i><div><strong>发起申请</strong><span>{formatTime(detail.submittedAt)}</span></div></div>
            {definition.nodes.map((node, index) => {
              const current = node.key === activeTask?.nodeKey
              const stopped = Boolean(terminalLabel && detail.status !== 'APPROVED' && node.key === detail.currentTask?.nodeKey)
              const done = detail.status === 'APPROVED' || (!current && (completedNodes.size > index || detail.history.filter((item) => item.action === 'APPROVE').length > index))
              return <div key={node.key} className={`approval-node ${current ? 'approval-node--current' : stopped ? 'approval-node--stopped' : done ? 'approval-node--done' : ''}`}>
                <i>{stopped ? <CloseCircleFilled /> : done ? <CheckCircleFilled /> : <ClockCircleFilled />}</i>
                <div><strong>{node.name}</strong><span>{current ? approverTimelineSummary(detail.currentApproval) : stopped ? terminalLabel : done ? '已完成' : '未开始'}</span></div>
              </div>
            })}
            <div className={`approval-node ${detail.status === 'APPROVED' ? 'approval-node--done' : terminalLabel ? 'approval-node--stopped' : ''}`}>
              <i>{detail.status === 'APPROVED' ? <CheckCircleFilled /> : terminalLabel ? <CloseCircleFilled /> : <ClockCircleFilled />}</i>
              <div><strong>完成</strong><span>{terminalLabel ? `${terminalLabel} · ${formatTime(detail.completedAt)}` : '未开始'}</span></div>
            </div>
          </div> : <FloworaEmptyState title="暂无流程定义" />}
        </aside>
      </div>

      <section className="approval-detail-section approval-history-panel">
        <div className="approval-section-title"><div><span>AUDIT TRAIL</span><h3>审批记录</h3></div></div>
        <Timeline items={detail.history.map((item) => ({
          color: item.action === 'REJECT' ? 'red' : item.action === 'APPROVE' ? 'green' : 'blue',
          children: <div className="approval-history-item"><div><strong>{item.operatorName}</strong><Tag>{actionLabel[item.action] || item.action}</Tag><time>{formatTime(item.operatedAt)}</time></div><p>{item.comment || '无备注'}</p></div>,
        }))} />
      </section>

      <footer className="approval-detail-actions">
        <Button onClick={onClose}>关闭</Button>
        <Space wrap>
          {detail.allowedActions.includes('URGE') && <Button loading={actionLoading} onClick={() => onAction('URGE')}>催办</Button>}
          {detail.allowedActions.includes('CANCEL') && <Button loading={actionLoading} onClick={() => onAction('CANCEL')}>撤回</Button>}
          {detail.allowedActions.includes('REJECT') && <Button danger loading={actionLoading} onClick={() => onAction('REJECT')}>驳回</Button>}
          {detail.allowedActions.includes('APPROVE') && <Button className="approval-pass-button" loading={actionLoading} onClick={() => onAction('APPROVE')}>通过</Button>}
        </Space>
      </footer>
    </div> : null}
  </Drawer>
}
