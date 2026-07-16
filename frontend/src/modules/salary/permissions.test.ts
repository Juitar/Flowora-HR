import { describe, expect, it } from 'vitest'
import { hasAnySalaryPermission, salaryPermissions } from './permissions'

describe('salary permission contract', () => {
  it('fails closed when permissions are empty', () => {
    expect(hasAnySalaryPermission([], salaryPermissions.batchList)).toBe(false)
    expect(hasAnySalaryPermission(['salary:batch:create'], [])).toBe(false)
  })

  it('uses the frozen salary prefix and any-of batch access', () => {
    expect(hasAnySalaryPermission(['salary:batch:submit'], salaryPermissions.batchList)).toBe(true)
    expect(hasAnySalaryPermission(['sal:batch:submit'], salaryPermissions.batchList)).toBe(false)
    expect(hasAnySalaryPermission(['salary:payslip:publish'], salaryPermissions.batchCalculate)).toBe(false)
  })
})
