export const salaryPermissions = {
  accountManage: ['salary:account:manage'],
  itemManage: ['salary:item:manage'],
  batchCreate: ['salary:batch:create'],
  batchList: ['salary:batch:create', 'salary:batch:calculate', 'salary:batch:submit', 'salary:batch:audit'],
  batchDetails: ['salary:batch:calculate', 'salary:batch:submit', 'salary:batch:audit'],
  batchCalculate: ['salary:batch:calculate'],
  batchSubmit: ['salary:batch:submit'],
  batchPublish: ['salary:payslip:publish'],
  batchCancel: ['salary:batch:create'],
} as const

export function hasAnySalaryPermission(granted: readonly string[], required: readonly string[]): boolean {
  return required.length > 0 && required.some((permission) => granted.includes(permission))
}
