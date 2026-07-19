const ACTIVE_TASK_STATUSES = new Set(['PENDING', 'ESCALATED'])

const TERMINAL_PROCESS_LABELS: Record<string, string> = {
  APPROVED: '已通过',
  REJECTED: '已驳回',
  CANCELLED: '已撤回',
  TERMINATED: '已终止',
}

export function isActiveApprovalTask(processStatus: string, taskStatus?: string) {
  return processStatus === 'RUNNING' && Boolean(taskStatus && ACTIVE_TASK_STATUSES.has(taskStatus))
}

export function terminalProcessLabel(processStatus: string) {
  return TERMINAL_PROCESS_LABELS[processStatus]
}
