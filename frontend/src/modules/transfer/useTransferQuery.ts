import axios from 'axios'
import { useCallback, useEffect, useRef, useState } from 'react'
import { TransferApiError } from './api'
import type { RemoteState } from './types'

export function useTransferQuery<T>(loader: (signal: AbortSignal) => Promise<T>, dependencies: unknown[], initialData?: T) {
  const [token, setToken] = useState(0)
  const [state, setState] = useState<RemoteState<T>>({ status: 'idle' })
  const requestSequence = useRef(0)
  useEffect(() => {
    const controller = new AbortController()
    const requestId = ++requestSequence.current
    const isCurrent = () => !controller.signal.aborted && requestId === requestSequence.current
    setState(() => initialData === undefined
      ? { status: 'loading', message: undefined }
      : { status: 'success', data: initialData, message: undefined })
    loader(controller.signal).then((data) => {
      if (!isCurrent()) return
      const empty = Array.isArray(data) ? !data.length : Boolean(data && typeof data === 'object' && 'records' in data && !(data as { records: unknown[] }).records.length)
      setState({ status: empty ? 'empty' : 'success', data })
    }).catch((error: unknown) => {
      if (!isCurrent() || axios.isCancel(error)) return
      if (error instanceof TransferApiError) {
        setState({ status: error.kind === 'forbidden' ? 'forbidden' : error.kind === 'unavailable' ? 'unavailable' : 'error', message: error.message })
        return
      }
      setState({ status: 'error', message: error instanceof Error ? error.message : '未知错误' })
    })
    return () => controller.abort()
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...dependencies, token, initialData])
  return { state, retry: useCallback(() => setToken((value) => value + 1), []) }
}
