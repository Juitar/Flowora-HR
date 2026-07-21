import { ApartmentOutlined, SearchOutlined, TeamOutlined } from '@ant-design/icons'
import { AutoComplete, Input, Spin, type InputRef } from 'antd'
import type { DefaultOptionType } from 'antd/es/select'
import { useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { organizationApi } from '../../modules/organization-employee/api'
import type { OrganizationSearchResult } from '../../modules/organization-employee/types'

export type GlobalSearchRoute = {
  path: string
  label: string
  description?: string
}

type SearchOption = DefaultOptionType & { target?: string }

function matches(value: string, query: string) {
  return value.toLocaleLowerCase().includes(query.toLocaleLowerCase())
}

export function GlobalSearch({ routes }: { routes: GlobalSearchRoute[] }) {
  const navigate = useNavigate()
  const inputRef = useRef<InputRef>(null)
  const [query, setQuery] = useState('')
  const [people, setPeople] = useState<OrganizationSearchResult[]>([])
  const [loading, setLoading] = useState(false)
  const [failed, setFailed] = useState(false)

  const routeOptions = useMemo<SearchOption[]>(() => {
    const keyword = query.trim()
    if (!keyword) return []
    return routes
      .filter((item) => matches(item.label, keyword) || matches(item.description ?? '', keyword))
      .slice(0, 6)
      .map((item) => ({
        value: `route:${item.path}`,
        target: `route:${item.path}`,
        label: <SearchResult icon={<SearchOutlined />} title={item.label} description={item.description ?? '打开功能'} />,
      }))
  }, [query, routes])

  const peopleOptions = useMemo<SearchOption[]>(() => people.map((item) => ({
    value: `node:${item.nodeType}:${item.businessId}`,
    target: `node:${item.nodeType}:${item.businessId}`,
    label: <SearchResult
      icon={item.nodeType === 'EMPLOYEE' ? <TeamOutlined /> : <ApartmentOutlined />}
      title={item.name}
      description={item.nodeType === 'EMPLOYEE'
        ? [item.employeeNo, item.positionName].filter(Boolean).join(' · ') || '成员'
        : '组织部门'}
    />,
  })), [people])

  const options = useMemo(() => [
    ...(routeOptions.length ? [{ label: '功能', options: routeOptions }] : []),
    ...(peopleOptions.length ? [{ label: '成员与组织', options: peopleOptions }] : []),
  ], [peopleOptions, routeOptions])

  useEffect(() => {
    const keyword = query.trim()
    if (keyword.length < 2) {
      setPeople([])
      setLoading(false)
      setFailed(false)
      return
    }
    let active = true
    const controller = new AbortController()
    const timer = window.setTimeout(() => {
      setLoading(true)
      setFailed(false)
      void organizationApi.search(keyword, controller.signal)
        .then((value) => { if (active) setPeople(value) })
        .catch(() => { if (active) { setPeople([]); setFailed(true) } })
        .finally(() => { if (active) setLoading(false) })
    }, 250)
    return () => {
      active = false
      controller.abort()
      window.clearTimeout(timer)
    }
  }, [query])

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        inputRef.current?.focus()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [])

  const openTarget = (target: string) => {
    if (target.startsWith('route:')) navigate(target.slice('route:'.length))
    if (target.startsWith('node:EMPLOYEE:')) navigate(`/organization/employees?employeeId=${target.split(':')[2]}`)
    if (target.startsWith('node:DEPARTMENT:')) navigate(`/organization/tree?departmentId=${target.split(':')[2]}`)
    setQuery('')
    setPeople([])
  }

  const openSearch = () => {
    const keyword = query.trim()
    if (!keyword) return
    const exactRoute = routes.find((item) => item.label === keyword)
    if (exactRoute) openTarget(`route:${exactRoute.path}`)
    else navigate(`/organization/employees?keyword=${encodeURIComponent(keyword)}`)
  }

  return <AutoComplete
    className="global-search"
    options={options}
    value={query}
    onChange={setQuery}
    onSelect={(_, option) => {
      const selected = option as SearchOption
      openTarget(selected.target ?? String(selected.value ?? ''))
    }}
    onKeyDown={(event) => { if (event.key === 'Enter' && !options.length) openSearch() }}
    notFoundContent={query.trim().length >= 2
      ? loading ? <span className="global-search-empty"><Spin size="small" /> 正在搜索</span>
        : <span className="global-search-empty">{failed ? '成员搜索暂不可用' : '没有匹配的成员或功能'}</span>
      : null}
  >
    <Input ref={inputRef} prefix={<SearchOutlined />} allowClear aria-label="全局搜索" placeholder="搜索成员、文档或功能" />
  </AutoComplete>
}

function SearchResult({ icon, title, description }: { icon: ReactNode; title: string; description: string }) {
  return <span className="global-search-result"><span className="global-search-result-icon">{icon}</span><span><strong>{title}</strong><small>{description}</small></span></span>
}
