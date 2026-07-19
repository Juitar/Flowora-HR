import type { TransferListItem } from './types'

const terminalNodeNames: Record<number, string> = {
  2: '完成',
  3: '已驳回',
  4: '已撤回',
  5: '完成',
  6: '已放弃',
  7: '已终止',
}

export function currentFlowNode(item: TransferListItem) {
  return terminalNodeNames[item.status] ?? item.currentNodeName ?? '--'
}
