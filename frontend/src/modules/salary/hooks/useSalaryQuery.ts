import { useCallback, useEffect, useRef, useState } from 'react'
import axios from 'axios'
import { SalaryApiError } from '../api/salaryApi'
import type { RemoteState } from '../types/salary'

export function useSalaryQuery<T>(loader: (signal: AbortSignal) => Promise<T>, dependencies: unknown[]) {
  const [token, setToken] = useState(0)
  const [state, setState] = useState<RemoteState<T>>({ status: 'idle' })
  const requestSequence = useRef(0)
  useEffect(() => {
    const controller = new AbortController()
    const requestId = ++requestSequence.current
    const isCurrent = () => !controller.signal.aborted && requestId === requestSequence.current
    setState((current) => ({ ...current, status: 'loading', message: undefined }))
    loader(controller.signal).then((data) => {
      if (!isCurrent()) return
      const empty = Array.isArray(data) ? data.length === 0 : Boolean(data && typeof data === 'object' && 'records' in data && Array.isArray((data as { records?: unknown[] }).records) && (data as { records: unknown[] }).records.length === 0)
      setState({ status: empty ? 'empty' : 'success', data })
    }).catch((error: unknown) => {
      if (!isCurrent() || axios.isCancel(error)) return
      if (error instanceof SalaryApiError) setState({ status: error.kind === 'forbidden' ? 'forbidden' : error.kind === 'unavailable' ? 'unavailable' : 'error', message: error.message })
      else setState({ status: 'error', message: error instanceof Error ? error.message : '未知错误' })
    })
    return () => {
      controller.abort()
      if (requestId === requestSequence.current) requestSequence.current += 1
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...dependencies, token])
  return { state, retry: useCallback(() => setToken((value) => value + 1), []) }
}
