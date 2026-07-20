const weights = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]
const checkCodes = '10X98765432'

export function normalizeChineseResidentIdCard(value: string): string | undefined {
  const normalized = value.trim().toUpperCase()
  if (!/^[1-9]\d{16}[0-9X]$/.test(normalized)) return undefined
  const year = Number(normalized.slice(6, 10))
  const month = Number(normalized.slice(10, 12))
  const day = Number(normalized.slice(12, 14))
  const birthday = new Date(year, month - 1, day)
  if (birthday.getFullYear() !== year || birthday.getMonth() !== month - 1 || birthday.getDate() !== day) return undefined
  const sum = weights.reduce((total, weight, index) => total + Number(normalized[index]) * weight, 0)
  return checkCodes[sum % 11] === normalized[17] ? normalized : undefined
}
