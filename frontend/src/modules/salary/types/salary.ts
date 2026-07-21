export type Identifier = string | number

export interface PageResult<T> { total: number; page: number; pageSize: number; records: T[] }

export interface SalaryEmployeeCandidate { employeeId: Identifier; employeeNo: string; name: string; departmentId: Identifier; departmentName: string; status: number }
export interface SalaryDepartmentCandidate { departmentId: Identifier; departmentName: string; status: string }

export interface SalaryAccount {
  id: Identifier
  accountName: string
  description?: string | null
  scopeType: string
  scopeValues: string[]
  effectiveDate: string
  status: string
  createTime: string
  updateTime: string
}

export interface SalaryAccountPayload {
  accountName: string
  description?: string | null
  scopeType: string
  scopeValues: Array<string | number>
  effectiveDate: string
  status: string
}

export interface SalaryItem {
  id: Identifier
  accountId: Identifier
  itemCode: string
  itemName: string
  itemType: string
  formulaExpression?: string | null
  defaultAmount?: number | null
  editable: boolean
  sortOrder: number
  status: string
}

export interface SalaryItemPayload {
  accountId: Identifier
  itemCode: string
  itemName: string
  itemType: string
  formulaExpression?: string | null
  defaultAmount?: number | null
  editable: boolean
  sortOrder: number
  status: string
}

export interface SalaryBatch {
  id: Identifier
  salaryMonth: string
  batchName: string
  businessCode: string
  employeeScope: string
  status: string
  totalGrossSalary?: number | null
  totalDeduction?: number | null
  totalTax?: number | null
  totalNetSalary?: number | null
  retryCount?: number | null
  lastFailureType?: string | null
  lastFailureMessage?: string | null
  calculateTime?: string | null
  submitTime?: string | null
  approveTime?: string | null
  publishTime?: string | null
  paidTime?: string | null
  version: number
}

export interface SalaryDetail {
  id: Identifier
  employeeId: Identifier
  itemCode: string
  itemName: string
  amount: number
  sourceType: string
  remark?: string | null
}

export interface SalaryAttempt {
  id: Identifier
  attemptNo: number
  triggerType: string
  status: string
  failureType?: string | null
  errorCode?: string | null
  errorMessage?: string | null
  handlingRemark?: string | null
  startedTime?: string | null
  finishedTime?: string | null
  operatorId?: Identifier | null
}

export interface SalaryAdjustment {
  id: Identifier
  batchId: Identifier
  employeeId: Identifier
  itemCode: string
  beforeAmount: number
  afterAmount: number
  reason: string
  operatorId: Identifier
  createTime: string
}

export interface SalaryBatchDetails {
  batch: SalaryBatch
  details: SalaryDetail[]
  attempts: SalaryAttempt[]
  adjustments: SalaryAdjustment[]
}

export interface SalaryOverview {
  salaryMonth: string
  batchCount: number
  employeeCount: number
  totalGrossSalary: number
  totalDeduction: number
  totalTax: number
  totalNetSalary: number
  statusDistribution: Array<{ status: string; count: number }>
  netSalaryTrend: Array<{ month: string; value: number }>
  costTrend: Array<{ month: string; grossSalary: number; netSalary: number }>
  itemComposition: Array<{ itemName: string; amount: number }>
  salaryChangeDistribution: Array<{ range: string; count: number }>
}

export type RemoteStatus = 'idle' | 'loading' | 'success' | 'empty' | 'forbidden' | 'unavailable' | 'error'
export interface RemoteState<T> { status: RemoteStatus; data?: T; message?: string }
