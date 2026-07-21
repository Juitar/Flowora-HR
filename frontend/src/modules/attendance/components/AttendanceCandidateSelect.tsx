import { Select, Spin } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { attendanceApi } from '../api/attendanceApi'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import type { Identifier } from '../types/attendance'

export function EmployeeCandidateSelect({ value, onChange, mode, departmentIds, disabled }: {
  value?: Identifier | Identifier[]
  onChange?: (value: Identifier | Identifier[]) => void
  mode?: 'multiple'
  departmentIds?: Identifier[]
  disabled?: boolean
}) {
  const [keyword, setKeyword] = useState('')
  const [page, setPage] = useState(1)
  const query = useAttendanceQuery((signal) => attendanceApi.employeeCandidates({ keyword: keyword || undefined, departmentIds, page, pageSize: 50 }, signal), [keyword, page, departmentIds?.join(',')])
  const [cache, setCache] = useState<Record<string, { value: string; label: string }>>({})
  useEffect(() => {
    if (!query.state.data) return
    setCache((current) => ({ ...current, ...Object.fromEntries(query.state.data!.records.map((item) => [String(item.employeeId), { value: String(item.employeeId), label: `${item.name} / ${item.employeeNo} / ${item.departmentName}` }])) }))
  }, [query.state.data])
  const options = useMemo(() => Object.values(cache), [cache])
  return <Select showSearch allowClear disabled={disabled} mode={mode} value={Array.isArray(value) ? value.map(String) : value == null ? undefined : String(value)} options={options} filterOption={false} loading={query.state.status === 'loading'} placeholder="搜索姓名、工号或选择员工" onSearch={(next) => { setKeyword(next.trim()); setPage(1); setCache({}) }} onChange={(next) => onChange?.(Array.isArray(next) ? next : next)} onPopupScroll={(event) => { const target = event.currentTarget; if (target.scrollTop + target.clientHeight >= target.scrollHeight - 12 && query.state.data && page * 50 < query.state.data.total) setPage((current) => current + 1) }} notFoundContent={query.state.status === 'loading' ? <Spin size="small" /> : query.state.message ?? '没有可选员工'} />
}

export function DepartmentCandidateSelect({ value, onChange, mode = 'multiple' }: {
  value?: Identifier[]
  onChange?: (value: Identifier[]) => void
  mode?: 'multiple'
}) {
  const [keyword, setKeyword] = useState('')
  const [page, setPage] = useState(1)
  const query = useAttendanceQuery((signal) => attendanceApi.departmentCandidates({ keyword: keyword || undefined, page, pageSize: 50 }, signal), [keyword, page])
  const [cache, setCache] = useState<Record<string, { value: string; label: string }>>({})
  useEffect(() => {
    if (!query.state.data) return
    setCache((current) => ({ ...current, ...Object.fromEntries(query.state.data!.records.map((item) => [String(item.departmentId), { value: String(item.departmentId), label: item.departmentName }])) }))
  }, [query.state.data])
  return <Select showSearch allowClear mode={mode} value={value?.map(String)} options={Object.values(cache)} filterOption={false} loading={query.state.status === 'loading'} placeholder="搜索并选择部门" onSearch={(next) => { setKeyword(next.trim()); setPage(1); setCache({}) }} onChange={(next) => onChange?.(next)} onPopupScroll={(event) => { const target = event.currentTarget; if (target.scrollTop + target.clientHeight >= target.scrollHeight - 12 && query.state.data && page * 50 < query.state.data.total) setPage((current) => current + 1) }} notFoundContent={query.state.status === 'loading' ? <Spin size="small" /> : query.state.message ?? '没有可选部门'} />
}
