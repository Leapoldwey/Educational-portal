import { getAccessToken } from '@/modules/auth/utils/tokenStorage'
import { getActorType } from '@/shared/utils/actorType'

export async function downloadFile(
  url: string,
  options: {
    actorType?: 'TUTOR' | 'STUDENT'
    defaultFilename?: string
  } = {}
): Promise<void> {
  const token = getAccessToken()
  const headers: Record<string, string> = {}
  
  if (token) {
    headers['Authorization'] = `Bearer ${token}`
  }
  
  if (options.actorType) {
    headers['X-Actor-Type'] = options.actorType
  } else {
    const actorType = getActorType()
    if (actorType) {
      headers['X-Actor-Type'] = actorType
    }
  }

  const response = await fetch(url, {
    method: 'GET',
    credentials: 'include',
    headers,
  })

  if (!response.ok) {
    throw new Error(`Ошибка скачивания: ${response.status} ${response.statusText}`)
  }

  const blob = await response.blob()
  const disposition = response.headers.get('Content-Disposition')
  
  let filename = options.defaultFilename || 'download'
  if (disposition) {
    
    const utf8Match = disposition.match(/filename\*=UTF-8''(.+)/)
    if (utf8Match) {
      filename = decodeURIComponent(utf8Match[1])
    } else {
      
      const simpleMatch = disposition.match(/filename="?([^";]+)"?/)
      if (simpleMatch) {
        filename = simpleMatch[1].trim()
      } else {
        const noQuotesMatch = disposition.match(/filename=([^;]+)/)
        if (noQuotesMatch) {
          filename = noQuotesMatch[1].trim()
        }
      }
    }
  }

  if (!filename.includes('.')) {
    const contentType = response.headers.get('Content-Type')
    if (contentType) {
      const mimeType = contentType.split(';')[0].trim()
      const extensionMap: Record<string, string> = {
        'application/pdf': 'pdf',
        'application/msword': 'doc',
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document': 'docx',
        'application/vnd.ms-excel': 'xls',
        'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet': 'xlsx',
        'image/jpeg': 'jpg',
        'image/png': 'png',
        'image/gif': 'gif',
        'text/plain': 'txt',
        'application/zip': 'zip',
        'application/x-rar-compressed': 'rar',
      }
      const extension = extensionMap[mimeType] || mimeType.split('/')[1]?.split(';')[0]
      if (extension && extension !== 'octet-stream' && extension !== 'stream') {
        filename = `${filename}.${extension}`
      }
    }
  }

  const urlObj = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = urlObj
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  window.URL.revokeObjectURL(urlObj)
}
