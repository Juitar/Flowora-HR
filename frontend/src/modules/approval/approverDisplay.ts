import type { ProcessCurrentApproval } from './types'

export function approverFieldLabel(approval?: ProcessCurrentApproval | null) {
  return approval?.mode === 'CANDIDATE_POOL' ? '候选审批人' : '当前审批人'
}

export function approverNames(approval?: ProcessCurrentApproval | null) {
  const names = approval?.approvers.map((item) => item.displayName).filter(Boolean) ?? []
  return names.length ? names.join('、') : '-'
}

export function approverSummary(approval?: ProcessCurrentApproval | null) {
  if (!approval) return '-'
  const names = approverNames(approval)
  return approval.mode === 'CANDIDATE_POOL' ? `待领取 · ${names}` : names
}

export function approverTimelineSummary(approval?: ProcessCurrentApproval | null) {
  if (!approval) return '处理中'
  return approval.mode === 'CANDIDATE_POOL'
    ? `候选 ${approval.approvers.length} 人 · 处理中`
    : `${approverNames(approval)} · 处理中`
}
