export type Identifier = string | number
export interface PageResult<T> { total: number; page: number; pageSize: number; records: T[] }
export interface QualityResponse<T> { data?: T | null; dataQualityStatus: 'VALID' | 'DEGRADED' | 'INVALID'; dataAsOf: string; qualityIssueCount: number; fallbackUsed: boolean; qualityMessage?: string | null }
export interface HrDashboardData { month: string; metrics: Record<string, number> }
export interface DepartmentRow { departmentId: Identifier; month: string; employeeCount: number; attendanceRate?: number | null; lateCount: number; leaveRequestEmployeeCount: number; earlyLeaveCount: number; absenceDays: number; overtimeHours: number; salaryCost?: number | null; averageSalary?: number | null; costCaliber: string; qualityStatus: string }
export interface TrendValue { month: string; value: number }
export interface DecisionDashboardData { month: string; costCaliber: string; totalLaborCost?: number | null; abnormalSalaryBatchCount: number; departmentCosts: DepartmentRow[]; salaryTrend: TrendValue[]; employeeTrend: TrendValue[] }
export interface ReportTableData { headers: string[]; sensitiveColumns: number[]; page: PageResult<Array<string | number | null>> }
export interface QualityIssue { id: Identifier; summaryMonth: string; dataDomain: string; sourceType: string; sourceId?: Identifier | null; departmentId?: Identifier | null; ruleCode: string; severity: string; message: string; status: string; ignoreReason?: string | null; detectedTime: string; resolvedTime?: string | null }
export interface ExportTask { id: Identifier; reportType: string; status: string; fileId?: Identifier | null; errorCode?: string | null; errorMessage?: string | null; startTime?: string | null; finishTime?: string | null; expireTime?: string | null; createTime: string }
export type ReportView = 'hr' | 'department' | 'attendance' | 'salary' | 'decision'
export type RemoteStatus = 'idle' | 'loading' | 'success' | 'empty' | 'forbidden' | 'unavailable' | 'error'
export interface RemoteState<T> { status: RemoteStatus; data?: T; message?: string }
