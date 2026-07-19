import type { AiPageContext } from './api'

const forbiddenKey = /(password|captcha|token|secret|authorization|credential|idcard|bankcard|bank|salary|grosssalary|netsalary|phone|email|attachment|fileurl)/i

export function buildAiPageContext(input: {
  route: string
  search?: string
  pageName?: string
  contextVersion: number
  candidate?: Partial<AiPageContext>
}): AiPageContext {
  const route = input.route || '/dashboard'
  const params = new URLSearchParams(input.search ?? '')
  const base: AiPageContext = {
    route,
    module: routeModule(route),
    pageName: input.pageName,
    contextVersion: input.contextVersion,
  }
  if (route.startsWith('/profile/attendance')) {
    base.uiState = cleanPick({ ...input.candidate?.uiState, month: params.get('month') ?? input.candidate?.uiState?.month, selectedDate: params.get('date') ?? input.candidate?.uiState?.selectedDate, secondaryView: params.get('tab') ?? input.candidate?.uiState?.secondaryView }, ['month', 'selectedDate', 'secondaryView'])
  } else if (route.startsWith('/profile')) {
    base.uiState = cleanPick({ ...input.candidate?.uiState, secondaryView: params.get('tab') ?? input.candidate?.uiState?.secondaryView }, ['secondaryView'])
  } else if (route.startsWith('/approvals')) {
    base.uiState = cleanPick({ ...input.candidate?.uiState, tab: params.get('tab') ?? input.candidate?.uiState?.tab, status: params.get('status') ?? input.candidate?.uiState?.status, type: params.get('type') ?? input.candidate?.uiState?.type, keyword: params.get('keyword') ?? input.candidate?.uiState?.keyword }, ['tab', 'status', 'type', 'keyword'])
  } else if (/^\/me\/attendance\/(leaves|overtimes|repairs)\/new$/.test(route)) {
    base.entity = cleanPick(input.candidate?.entity, ['draftRef'])
    base.uiState = cleanPick({ ...input.candidate?.uiState, formType: route.split('/')[3] }, ['formType'])
  }
  return base
}

function cleanPick(source: Record<string, unknown> | undefined, allowed: string[]): Record<string, unknown> | undefined {
  if (!source) return undefined
  const result: Record<string, unknown> = {}
  for (const key of allowed) {
    const value = source[key]
    if (!forbiddenKey.test(key) && isSafeScalar(value)) result[key] = value
  }
  return Object.keys(result).length ? result : undefined
}

function isSafeScalar(value: unknown): boolean {
  return typeof value === 'string' ? value.length <= 200 : typeof value === 'number' || typeof value === 'boolean'
}

export function routeModule(route: string): string {
  if (route.startsWith('/me/attendance') || route.startsWith('/attendance')) return 'attendance'
  return route.split('/')[1] || 'dashboard'
}
