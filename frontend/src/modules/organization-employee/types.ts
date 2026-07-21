export type Id = string
export type RemoteStatus = 'idle' | 'loading' | 'success' | 'empty' | 'forbidden' | 'unavailable' | 'error'
export interface RemoteState<T> { status: RemoteStatus; data?: T; message?: string }
export interface Department { id: Id; name: string; code: string; parentId?: Id | null; parentName?: string | null; level: number; managerId?: Id | null; managerName?: string | null; sortOrder: number; description?: string | null; employeeCount: number; children: Department[] }
export interface DepartmentManagerCandidate { employeeId: Id; employeeNo: string; name: string; positionId?: Id | null; positionName?: string | null; jobLevel?: string | null }
export interface OrganizationNode { nodeId: Id; nodeType: 'DEPARTMENT' | 'EMPLOYEE' | string; businessId: Id; parentNodeId?: Id | null; name: string; departmentCode?: string | null; managerEmployeeId?: Id | null; managerName?: string | null; employeeNo?: string | null; positionName?: string | null; jobLevel?: string | null; employeeStatus?: string | null; departmentManager: boolean; sortOrder?: number | null; hasChildren: boolean; childDepartmentCount: number; directEmployeeCount: number; totalEmployeeCount: number; children: OrganizationNode[] }
export interface OrganizationTree { nodes: OrganizationNode[]; dataVersion: string }
export interface OrganizationChildren { records: OrganizationNode[]; nextCursor?: string | null; hasMore: boolean; dataVersion: string }
export interface OrganizationSearchResult { nodeId: Id; nodeType: string; businessId: Id; parentNodeId?: Id | null; name: string; employeeNo?: string | null; positionName?: string | null; ancestorNodeIds: Id[] }
export interface Position { id: Id; name: string; sequence: string; departmentId?: Id | null; departmentName?: string | null; parentPositionId?: Id | null; parentPositionName?: string | null; levelRange: string; defaultProbation: number; description?: string | null; createTime: string }
export interface FieldPermissions { viewableFields: string[]; editableFields: string[]; readonlyFields: string[]; flowRequiredFields: string[] }
export interface EmployeeListItem { id: Id; employeeNo: string; name: string; departmentId: Id; departmentName: string; positionId: Id; positionName: string; jobLevel?: string | null; status: number; hireDate: string; phone?: string | null }
export interface EmployeePage { total: number; page: number; pageSize: number; records: EmployeeListItem[]; fieldPermissions: FieldPermissions }
export interface EmployeeDetail { id: Id; employeeNo: string; userId?: Id | null; accountStatus?: string | null; status: number; hireDate: string; hireType: number; version: number; personalInfo: Record<string, unknown>; workInfo: Record<string, unknown>; salaryInfo?: Record<string, unknown> | null }
export interface EmployeeTask { taskId: string; status: string; total: number; successCount: number; failureCount: number; attachmentId?: Id | null; fileName?: string | null; message?: string | null }
export interface ChangeLog { id?: Id; fieldName: string; fieldDesc: string; oldValue?: string | null; newValue?: string | null; changeType: string; createTime?: string | null }
export interface PageResult<T> { total: number; page: number; pageSize: number; records: T[] }
export interface EmployeeQuery { keyword?: string; departmentIds?: Id[]; positionIds?: Id[]; statuses?: number[]; jobLevels?: string[]; hireDateStart?: string; hireDateEnd?: string; page: number; pageSize: number; sortField?: 'hireDate' | 'employeeNo' | 'name'; sortOrder?: 'ASC' | 'DESC' }
