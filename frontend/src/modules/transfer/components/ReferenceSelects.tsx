import { Button, Select, Spin } from 'antd'
import { useEffect, useState } from 'react'
import { organizationApi } from '../../organization-employee/api'
import { transferApi } from '../api'
import type { Department, EmployeeListItem, Position } from '../../organization-employee/types'
import { salaryApi } from '../../salary/api/salaryApi'
import type { SalaryAccount } from '../../salary/types/salary'
import type { ResignationCandidate } from '../types'
export function EmployeeSelect({ value, onChange, disabled, departmentId, excludeEmployeeId }: { value?: string; onChange?: (value: string) => void; disabled?: boolean; departmentId?: string; excludeEmployeeId?: string }) {
  const [options, setOptions] = useState<EmployeeListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string>()
  const normalizedValue = value == null ? undefined : String(value)

  const load = async (keyword?: string) => {
    setLoading(true)
    setLoadError(undefined)
    try {
      setOptions((await organizationApi.employees({
        keyword,
        departmentIds: departmentId ? [departmentId] : undefined,
        statuses: departmentId ? [1, 2] : undefined,
        page: 1,
        pageSize: 20,
        sortField: 'name',
        sortOrder: 'ASC'
      })).records.filter((item) => item.id !== excludeEmployeeId))
    } catch (error) {
      setOptions([])
      setLoadError(error instanceof Error ? error.message : '员工加载失败，请重试')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [departmentId, excludeEmployeeId])

  useEffect(() => {
    if (!normalizedValue || options.some((item) => item.id === normalizedValue)) return
    void organizationApi.employee(normalizedValue).then((detail) => {
      const name = typeof detail.personalInfo.name === 'string' ? detail.personalInfo.name : '员工'
      setOptions((current) => current.some((item) => item.id === detail.id) ? current : [{ id: detail.id, employeeNo: detail.employeeNo, name, departmentId: String(detail.workInfo.departmentId ?? ''), departmentName: '', positionId: String(detail.workInfo.positionId ?? ''), positionName: '', jobLevel: typeof detail.workInfo.jobLevel === 'string' ? detail.workInfo.jobLevel : null, status: detail.status, hireDate: detail.hireDate }, ...current])
    }).catch(() => undefined)
  }, [normalizedValue, options])

  const notFoundContent = loading ? (
    <Spin size="small" />
  ) : loadError ? (
    <span>{loadError}</span>
  ) : (
    '暂无符合条件的员工'
  )

  return (
    <Select
      value={normalizedValue}
      onChange={onChange}
      disabled={disabled || Boolean(departmentId === undefined && excludeEmployeeId)}
      loading={loading}
      showSearch
      filterOption={false}
      onSearch={load}
      placeholder="搜索并选择员工"
      notFoundContent={notFoundContent}
      options={options.map((item) => ({ value: item.id, label: `${item.name} · ${item.employeeNo}` }))}
    />
  )
}

export function ResignationEmployeeSelect({ value, onChange, involuntary, disabled }: { value?: string; onChange?: (value: string) => void; involuntary: boolean; disabled?: boolean }) {
  const [options, setOptions] = useState<ResignationCandidate[]>([])
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string>()

  const load = async (keyword?: string) => {
    setLoading(true)
    setLoadError(undefined)
    try {
      setOptions(await transferApi.resignationCandidates(involuntary, keyword))
    } catch (error) {
      setOptions([])
      setLoadError(error instanceof Error ? error.message : '候选员工加载失败，请重试')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [involuntary])

  const notFoundContent = loading ? (
    <Spin size="small" />
  ) : loadError ? (
    <span>{loadError}</span>
  ) : (
    '暂无符合条件的离职候选员工'
  )

  return (
    <Select
      value={value}
      onChange={onChange}
      disabled={disabled}
      loading={loading}
      showSearch
      filterOption={false}
      onSearch={load}
      placeholder={involuntary ? '搜索可发起非自愿离职的员工' : '搜索并选择员工'}
      notFoundContent={notFoundContent}
      options={options.map((item) => ({ value: item.employeeId, label: `${item.name} · ${item.employeeNo}${item.departmentName ? ` · ${item.departmentName}` : ''}` }))}
    />
  )
}
export function ResignationHandoverSelect({ employeeId, value, onChange }: { employeeId?: string; value?: string; onChange?: (value: string) => void }) { const [departmentId, setDepartmentId] = useState<string>(); useEffect(() => { if (!employeeId) { setDepartmentId(undefined); return } organizationApi.employee(employeeId).then((employee) => setDepartmentId(employee.workInfo.departmentId as string | undefined)).catch(() => setDepartmentId(undefined)) }, [employeeId]); return <EmployeeSelect value={value} onChange={onChange} departmentId={departmentId} excludeEmployeeId={employeeId} disabled={Boolean(employeeId && !departmentId)} /> }
function flattenDepartments(items: Department[]): Array<{ id: string; name: string }> { return items.flatMap((item) => [{ id: item.id, name: item.name }, ...flattenDepartments(item.children ?? [])]) }
export function DepartmentSelect({ value, onChange, flow }: { value?: string; onChange?: (value: string) => void; flow?: 'onboarding' | 'job-transfer' }) { const [options, setOptions] = useState<Array<{ id: string; name: string }>>([]); const [loading, setLoading] = useState(false); const [loadError, setLoadError] = useState<string>(); const [retryVersion, setRetryVersion] = useState(0); const resolvedFlow = flow ?? (window.location.pathname.includes('/transfer') ? 'job-transfer' : 'onboarding'); useEffect(() => { let ignored = false; const load = resolvedFlow === 'job-transfer' ? transferApi.jobTransferDepartments : transferApi.onboardingDepartments; setLoading(true); setLoadError(undefined); load().then((items) => { if (!ignored) setOptions(items.map((item) => ({ id: item.departmentId, name: item.departmentName }))) }).catch((error) => { if (!ignored) { setOptions([]); setLoadError(error instanceof Error ? error.message : '部门数据加载失败，请重试') } }).finally(() => { if (!ignored) setLoading(false) }); return () => { ignored = true } }, [resolvedFlow, retryVersion]); const notFoundContent = loading ? <Spin size="small" /> : loadError ? <span>{loadError}<Button type="link" size="small" onClick={() => setRetryVersion((version) => version + 1)}>重试</Button></span> : '暂无可用部门'; return <Select value={value} onChange={onChange} loading={loading} showSearch optionFilterProp="label" placeholder="选择部门" notFoundContent={notFoundContent} options={options.map((item) => ({ value: item.id, label: item.name }))} /> }
export function PositionSelect({ value, onChange, departmentId, onPositionChange, excludeCeo = false }: { value?: string; onChange?: (value: string) => void; departmentId?: string; onPositionChange?: (position?: Position) => void; excludeCeo?: boolean }) {
  const [options, setOptions] = useState<Position[]>([])
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string>()

  useEffect(() => {
    if (!departmentId) {
      setOptions([])
      return
    }
    setLoading(true)
    setLoadError(undefined)
    organizationApi.positions({ departmentId })
      .then(setOptions)
      .catch((error) => {
        setOptions([])
        setLoadError(error instanceof Error ? error.message : '职位加载失败，请重试')
      })
      .finally(() => {
        setLoading(false)
      })
  }, [departmentId])

  const notFoundContent = loading ? (
    <Spin size="small" />
  ) : loadError ? (
    <span>{loadError}</span>
  ) : (
    '暂无可用职位'
  )

  return (
    <Select
      value={value}
      onChange={(next) => {
        onChange?.(next)
        onPositionChange?.(options.find((item) => item.id === next))
      }}
      disabled={!departmentId}
      loading={loading}
      showSearch
      optionFilterProp="label"
      placeholder={departmentId ? '选择职位' : '请先选择部门'}
      notFoundContent={notFoundContent}
      options={options.filter((item) => !(excludeCeo || window.location.pathname.includes('/onboarding')) || item.name.trim().toUpperCase() !== 'CEO').map((item) => ({ value: item.id, label: item.name }))}
    />
  )
}

export function SalaryAccountSelect({ value, onChange }: { value?: string; onChange?: (value: string) => void }) {
  const [options, setOptions] = useState<SalaryAccount[]>([])
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string>()

  useEffect(() => {
    setLoading(true)
    setLoadError(undefined)
    salaryApi.accounts({ page: 1, size: 100, status: 'ENABLED' })
      .then((result) => setOptions(result.records))
      .catch((error) => {
        setOptions([])
        setLoadError(error instanceof Error ? error.message : '账套加载失败，请重试')
      })
      .finally(() => {
        setLoading(false)
      })
  }, [])

  const notFoundContent = loading ? (
    <Spin size="small" />
  ) : loadError ? (
    <span>{loadError}</span>
  ) : (
    '暂无薪资账套'
  )

  return (
    <Select
      value={value}
      onChange={onChange}
      loading={loading}
      showSearch
      optionFilterProp="label"
      placeholder="选择薪资账套"
      notFoundContent={notFoundContent}
      options={options.map((item) => ({ value: String(item.id), label: item.accountName }))}
    />
  )
}
