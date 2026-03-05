

export function parseRuDateTime(value: string): Date | null {
  if (!value) return null
  const match = value.match(/^(\d{2})\.(\d{2})\.(\d{4})(?: (\d{2}):(\d{2}))?$/)
  if (!match) return null
  const [, day, month, year, hours = '0', minutes = '0'] = match
  return new Date(
    Number(year),
    Number(month) - 1, 
    Number(day),
    Number(hours),
    Number(minutes)
  )
}

export function extractTimeFromBackend(value: string | null | undefined): string {
  if (!value) return ''

  const match = value.match(/^(\d{2})\.(\d{2})\.(\d{4}) (\d{2}):(\d{2})$/)

  if (match) {
    const [, , , , hours, minutes] = match
    return `${hours}:${minutes}`
  }

  const timeMatch = value.match(/(\d{2}):(\d{2})/)
  if (timeMatch) return `${timeMatch[1]}:${timeMatch[2]}`

  return value
}

export function formatDate(value: string): string {
  if (!value) return '—'

  if (/^\d{2}\.\d{2}\.\d{4}$/.test(value)) {
    return value
  }

  const isoMatch = value.match(/^(\d{4})-(\d{2})-(\d{2})/)
  if (isoMatch) {
    const [, year, month, day] = isoMatch
    return `${day}.${month}.${year}`
  }

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const day = String(date.getDate()).padStart(2, '0')
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const year = date.getFullYear()
  return `${day}.${month}.${year}`
}

export function formatSlotDateTime(dateStr: string, timeStr: string): string {
  if (!dateStr || !timeStr) return '—'

  if (timeStr.includes('T')) {
    const date = new Date(timeStr)
    if (Number.isNaN(date.getTime())) return `${dateStr} ${timeStr}`
    const day = String(date.getDate()).padStart(2, '0')
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const year = date.getFullYear()
    const hours = String(date.getHours()).padStart(2, '0')
    const minutes = String(date.getMinutes()).padStart(2, '0')
    return `${day}.${month}.${year} ${hours}:${minutes}`
  }

  const dateMatch = dateStr.match(/^(\d{4})-(\d{2})-(\d{2})$/)
  const timeMatch = timeStr.trim().match(/^(\d{1,2}):(\d{2})/)
  
  if (dateMatch && timeMatch) {
    const year = parseInt(dateMatch[1], 10)
    const month = parseInt(dateMatch[2], 10) - 1 
    const day = parseInt(dateMatch[3], 10)
    const hours = parseInt(timeMatch[1], 10)
    const minutes = parseInt(timeMatch[2], 10)
    const date = new Date(year, month, day, hours, minutes)
    
    if (Number.isNaN(date.getTime())) {
      return `${dateStr} ${timeStr}`
    }
    
    const formattedDay = String(date.getDate()).padStart(2, '0')
    const formattedMonth = String(date.getMonth() + 1).padStart(2, '0')
    const formattedYear = date.getFullYear()
    const formattedHours = String(date.getHours()).padStart(2, '0')
    const formattedMinutes = String(date.getMinutes()).padStart(2, '0')
    return `${formattedDay}.${formattedMonth}.${formattedYear} ${formattedHours}:${formattedMinutes}`
  }

  const iso = `${dateStr}T${timeStr.trim().slice(0, 5)}:00`
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) {
    return `${dateStr} ${timeStr}`
  }
  const day = String(date.getDate()).padStart(2, '0')
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const year = date.getFullYear()
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${day}.${month}.${year} ${hours}:${minutes}`
}

export function parseDateTimeToLocal(dateTimeStr: string | null | undefined): string {
  if (!dateTimeStr) return ''
  const match = dateTimeStr.match(/(\d{2})\.(\d{2})\.(\d{4})(?: (\d{2}):(\d{2}))?/)
  if (match) {
    const [, day, month, year, hours = '00', minutes = '00'] = match
    return `${year}-${month}-${day}T${hours}:${minutes}`
  }
  const iso = new Date(dateTimeStr)
  if (!Number.isNaN(iso.getTime())) {
    const y = iso.getFullYear()
    const m = String(iso.getMonth() + 1).padStart(2, '0')
    const d = String(iso.getDate()).padStart(2, '0')
    const h = String(iso.getHours()).padStart(2, '0')
    const min = String(iso.getMinutes()).padStart(2, '0')
    return `${y}-${m}-${d}T${h}:${min}`
  }
  return ''
}

export function dateTimeLocalToBackend(value: string): string {
  if (!value) return ''
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return ''
  const day = String(d.getDate()).padStart(2, '0')
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const year = d.getFullYear()
  const hours = String(d.getHours()).padStart(2, '0')
  const minutes = String(d.getMinutes()).padStart(2, '0')
  return `${day}.${month}.${year} ${hours}:${minutes}`
}
