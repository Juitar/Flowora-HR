import { describe, expect, it } from 'vitest'
import { visibleTransferNavigationItems } from './transferNavigation'

describe('visibleTransferNavigationItems', () => {
  it('shows a CEO only the process overview when it has read-only transfer permissions', () => {
    expect(visibleTransferNavigationItems(['emp-flow:transfer:view', 'emp-flow:transfer-detail:view']))
      .toEqual([{ to: '/hr/flows', label: '流程总览' }])
  })

  it('shows HR entry points only when their corresponding permissions are granted', () => {
    const permissions = ['emp-flow:onboarding:create', 'emp-flow:resignation-intent:view']
    expect(visibleTransferNavigationItems(permissions).map((item) => item.to)).toEqual([
      '/hr/flows', '/hr/flows/onboarding/new', '/hr/flows/onboarding/import', '/hr/resignation-intents',
    ])
  })
})
