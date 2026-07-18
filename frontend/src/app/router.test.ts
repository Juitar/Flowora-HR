import { describe, expect, it } from 'vitest'
import { matchRoutes } from 'react-router-dom'
import { transferFlowRoute } from './routePaths'

describe('transfer flow route', () => {
  it('assigns process detail URLs to the transfer route', () => {
    const matches = matchRoutes([{ path: transferFlowRoute }], '/hr/flows/process-100')

    expect(matches?.[0].route.path).toBe(transferFlowRoute)
  })
})
