export type TransferNavigationItem = {
  to: string
  label: string
  permission?: string
}

export const transferNavigationItems: TransferNavigationItem[] = [
  { to: '/hr/flows', label: '流程总览' },
  { to: '/hr/flows/onboarding/new', label: '发起入职', permission: 'emp-flow:onboarding:create' },
  { to: '/hr/flows/onboarding/import', label: '批量入职', permission: 'emp-flow:onboarding:create' },
  { to: '/hr/flows/regularization/new', label: '发起转正', permission: 'emp-flow:regularization:create' },
  { to: '/hr/flows/transfer/new', label: '发起调岗', permission: 'emp-flow:job-transfer:create' },
  { to: '/hr/flows/resignation/new', label: '发起离职', permission: 'emp-flow:resignation:create' },
  { to: '/hr/resignation-intents', label: '待处理离职意向', permission: 'emp-flow:resignation-intent:view' },
]

export function visibleTransferNavigationItems(permissions: string[]) {
  return transferNavigationItems.filter((item) => !item.permission || permissions.includes(item.permission))
}
