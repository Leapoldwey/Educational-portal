import { formatDate as formatRuDate, parseRuDateTime } from './dateParsing'

export function formatDateOnly(value?: string): string {
  if (!value) return '—'
  
  const ruDate = parseRuDateTime(value)
  if (ruDate) {
    const day = String(ruDate.getDate()).padStart(2, '0')
    const month = String(ruDate.getMonth() + 1).padStart(2, '0')
    const year = ruDate.getFullYear()
    return `${day}.${month}.${year}`
  }
  
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const day = String(date.getDate()).padStart(2, '0')
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const year = date.getFullYear()
  return `${day}.${month}.${year}`
}

export function formatDateTime(value?: string): string {
  if (!value) return '—'
  
  const ruDate = parseRuDateTime(value)
  if (ruDate) {
    const day = String(ruDate.getDate()).padStart(2, '0')
    const month = String(ruDate.getMonth() + 1).padStart(2, '0')
    const year = ruDate.getFullYear()
    const hours = String(ruDate.getHours()).padStart(2, '0')
    const minutes = String(ruDate.getMinutes()).padStart(2, '0')
    return `${day}.${month}.${year} ${hours}:${minutes}`
  }
  
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const day = String(date.getDate()).padStart(2, '0')
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const year = date.getFullYear()
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${day}.${month}.${year} ${hours}:${minutes}`
}
