import { Select, Spin } from 'antd'
import { useEffect, useState } from 'react'
import { salaryApi } from '../api/salaryApi'
import { useSalaryQuery } from '../hooks/useSalaryQuery'
import type { Identifier, PageResult, SalaryDepartmentCandidate, SalaryEmployeeCandidate } from '../types/salary'

export function SalaryScopeSelect({ kind, value, onChange }: { kind: 'DEPT' | 'EMPLOYEE'; value?: Identifier[]; onChange?: (value: Identifier[]) => void }) {
  const [keyword, setKeyword] = useState('')
  const [page, setPage] = useState(1)
  const query = useSalaryQuery<PageResult<SalaryEmployeeCandidate | SalaryDepartmentCandidate>>(async (signal) => kind === 'DEPT'
    ? await salaryApi.departmentCandidates({ keyword: keyword || undefined, page, pageSize: 50 }, signal)
    : await salaryApi.employeeCandidates({ keyword: keyword || undefined, page, pageSize: 50 }, signal), [kind, keyword, page])
  const [options, setOptions] = useState<Record<string, { value: string; label: string }>>({})
  useEffect(() => { setKeyword(''); setPage(1); setOptions({}) }, [kind])
  useEffect(() => {
    if (!query.state.data) return
    setOptions((current) => ({ ...current, ...Object.fromEntries(query.state.data!.records.map((item) => 'employeeId' in item ? [String(item.employeeId), { value: String(item.employeeId), label: `${item.name} / ${item.employeeNo} / ${item.departmentName}` }] : [String(item.departmentId), { value: String(item.departmentId), label: item.departmentName }])) }))
  }, [query.state.data])
  return <Select mode="multiple" showSearch allowClear filterOption={false} value={value?.map(String)} options={Object.values(options)} loading={query.state.status === 'loading'} placeholder={kind === 'DEPT' ? '搜索并选择部门' : '搜索姓名、工号或选择员工'} onSearch={(next) => { setKeyword(next.trim()); setPage(1); setOptions({}) }} onChange={(next) => onChange?.(next)} onPopupScroll={(event) => { const target = event.currentTarget; if (target.scrollTop + target.clientHeight >= target.scrollHeight - 12 && query.state.data && page * 50 < query.state.data.total) setPage((current) => current + 1) }} notFoundContent={query.state.status === 'loading' ? <Spin size="small" /> : query.state.message ?? '没有可选范围'} />
}
