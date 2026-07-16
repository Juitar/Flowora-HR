import type { Position } from '../organization-employee/types'

const LEVEL_RANGE = /^([MPS])(\d+)-\1(\d+)$/

export function jobLevelOptions(position?: Position): string[] {
  if (!position) return []
  const match = LEVEL_RANGE.exec(position.levelRange.trim())
  if (!match) return []
  const start = Number(match[2])
  const end = Number(match[3])
  if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || start > end) return []
  return Array.from({ length: end - start + 1 }, (_, index) => `${match[1]}${start + index}`)
}
