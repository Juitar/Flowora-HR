import type { PageResult, TransferListItem, TransferQuery } from './types'

const CACHE_PREFIX = 'flowora-transfer-overview:'
const CACHE_TTL_MS = 5 * 60 * 1000

interface TransferOverviewCacheEntry {
  savedAt: number
  data: PageResult<TransferListItem>
}

export function transferOverviewCacheKey(params: TransferQuery, identity: string): string {
  return `${CACHE_PREFIX}${JSON.stringify({
    identity,
    type: params.type ?? null,
    status: params.status ?? null,
    page: params.page,
    size: params.size,
    sortField: params.sortField,
    sortOrder: params.sortOrder,
  })}`
}

export function readTransferOverviewCache(key: string): PageResult<TransferListItem> | undefined {
  try {
    const raw = localStorage.getItem(key)
    if (!raw) return undefined
    const entry = JSON.parse(raw) as Partial<TransferOverviewCacheEntry>
    if (!entry.savedAt || Date.now() - entry.savedAt > CACHE_TTL_MS || !entry.data) {
      localStorage.removeItem(key)
      return undefined
    }
    return entry.data
  } catch {
    localStorage.removeItem(key)
    return undefined
  }
}

export function writeTransferOverviewCache(key: string, data: PageResult<TransferListItem>): void {
  try {
    localStorage.setItem(key, JSON.stringify({ savedAt: Date.now(), data } satisfies TransferOverviewCacheEntry))
  } catch {
    // Storage may be unavailable or full; the server remains authoritative.
  }
}

export function canUseTransferOverviewCacheFallback(status: string, hasCachedData: boolean): boolean {
  return hasCachedData && (status === 'error' || status === 'unavailable')
}
