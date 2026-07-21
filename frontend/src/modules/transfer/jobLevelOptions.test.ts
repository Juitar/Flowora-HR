import { describe, expect, it } from 'vitest'
import { jobLevelOptions } from './jobLevelOptions'

describe('jobLevelOptions', () => {
  it('expands a validated position level range', () => {
    expect(jobLevelOptions({ levelRange: 'P4-P6' } as never)).toEqual(['P4', 'P5', 'P6'])
    expect(jobLevelOptions({ levelRange: 'M1-M5' } as never)).toEqual(['M1', 'M2', 'M3', 'M4', 'M5'])
  })

  it('fails closed for malformed ranges', () => {
    expect(jobLevelOptions({ levelRange: 'P6-M4' } as never)).toEqual([])
    expect(jobLevelOptions({ levelRange: 'P6-P4' } as never)).toEqual([])
  })
})
