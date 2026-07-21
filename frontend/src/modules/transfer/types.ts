export type Id = string
export type RemoteStatus = 'idle' | 'loading' | 'success' | 'empty' | 'forbidden' | 'unavailable' | 'error'
export interface RemoteState<T> { status: RemoteStatus; data?: T; message?: string }
export interface PageResult<T> { total: number; page: number; pageSize: number; records: T[] }
export interface TransferListItem { processId: Id; processNo: string; transferType: string; targetEmployeeId?: Id | null; targetEmployeeName?: string | null; employeeNo?: string | null; departmentName?: string | null; positionName?: string | null; applicantId?: Id | null; applicantName?: string | null; processInstanceId?: Id | null; currentNodeName?: string | null; currentApproverName?: string | null; status: number; statusDesc: string; effectStatus?: string | null; effectErrorCode?: string | null; effectErrorMessage?: string | null; version: number; createTime: string; updateTime: string }
export interface RegularizationCandidate { employeeId: Id; employeeNo: string; name: string; departmentId: Id; positionId: Id; jobLevel?: string | null; hireDate: string; probationMonths: number }
export interface ApprovalTimelineItem { nodeName: string; approverName?: string | null; status: string; comment?: string | null; actionTime?: string | null }
export type TransferAction = 'submit' | 'withdraw' | 'delete' | 'resubmit' | 'urge' | 'abandon' | 'confirm-onboard'
export interface TransferDetail { process: TransferListItem; form: Record<string, unknown>; timeline: ApprovalTimelineItem[]; allowedActions: TransferAction[] }
export interface TransferCreateResult { processId: Id; processNo: string; status: number; statusDesc: string; processInstanceId?: Id | null; version: number; replayed: boolean }
export interface TransferActionResult { processId: Id; status: number; statusDesc: string; effectStatus?: string | null; version: number; replayed: boolean }
export interface ResignationIntent { intentId: Id; intentNo: string; employeeId: Id; employeeName?: string | null; employeeNo?: string | null; expectedResignDate?: string | null; reasonType: string; reasonDetail?: string | null; status: number; statusDesc: string; relatedProcessId?: Id | null; version: number; replayed: boolean }
export interface ExportTask { taskId: string; status: string; total: number; attachmentId?: Id | null; fileName?: string | null; message?: string | null }
export interface OnboardingImportTask { taskId: string; status: string; total: number; successCount: number; failureCount: number; attachmentId?: Id | null; message?: string | null }
export interface TransferQuery { type?: string; status?: number; page: number; size: number; sortField: string; sortOrder: 'ASC' | 'DESC' }
export interface OnboardingRequest { name: string; gender: number; phone: string; email: string; idCard: string; expectedHireDate: string; departmentId: Id; positionId: Id; hireType: number; probationMonths: number; probationRatio: number | string; contractType: number; contractExpireDate?: string; salaryAccountId: Id; baseSalary: number | string; jobLevel?: string; workLocation?: string; attachmentIds?: Id[] }
export interface RegularizationRequest { employeeId: Id; performanceEvaluation: string; resultType: number; extendedProbationEnd?: string; newBaseSalary?: number | string }
export interface JobTransferRequest { employeeId: Id; newDeptId: Id; effectiveDate: string; transferReason: string; newPositionId?: Id; newJobLevel?: string; newReportId?: Id; salaryAdjustment?: number | string }
export interface JobTransferReportCandidate { employeeId: Id; employeeNo: string; name: string; responsibleDepartmentId: Id }
export interface ResignationRequest { employeeId: Id; resignDate: string; resignReason: string; resignType: 'VOLUNTARY' | 'INVOLUNTARY'; handoverPersonId: Id; detailReason?: string; handoverNote?: string }
export interface ResignationCandidate { employeeId: Id; employeeNo: string; name: string; departmentId: Id; departmentName: string; status: number }
