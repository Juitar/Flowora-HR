import { describe, expect, it } from 'vitest'
import { buildAiPageContext } from './pageContextRegistry'

describe('buildAiPageContext', () => {
  it('keeps only registered route fields and removes sensitive nested candidates', () => {
    const context = buildAiPageContext({ route: '/approvals', search: '?tab=mine&status=PENDING', contextVersion: 3,
      candidate: { uiState: { keyword: 'annual', token: 'secret', salary: 1000, nested: { phone: '1' } } } })
    expect(context.uiState).toEqual({ tab: 'mine', status: 'PENDING', keyword: 'annual' })
    expect(JSON.stringify(context)).not.toMatch(/secret|salary|phone/i)
  })

  it('drops all entity and selection data for an unregistered route', () => {
    const context = buildAiPageContext({ route: '/reports', contextVersion: 4, candidate: { entity: { employeeId: '1' }, selection: { ids: ['1'] } } })
    expect(context).toEqual({ route: '/reports', module: 'reports', pageName: undefined, contextVersion: 4 })
  })
})
