
const env = import.meta.env

const base = (env.VITE_API_URL ?? 'http://localhost:8090').replace(/\/+$/, '')

const supportBase = (env.VITE_SUPPORT_URL ?? 'http://localhost:8089').replace(/\/+$/, '')
const logsBase = (env.VITE_LOGS_URL ?? 'http://localhost:8010').replace(/\/+$/, '')

export const apiConfig = {
  auth: `${base}/auth`,
  tutor: `${base}/tutor`,
  student: `${base}/student`,
  schedule: `${base}/schedule`,
  chat: `${base}/chat`,
  review: `${base}/review`,
  material: `${base}/material`,
  notification: `${base}/notification`,
  support: supportBase,
  logs: logsBase,
} as const

export function getChatSockJsEndpoint(): string {
  const base = `${env.VITE_API_URL ?? 'http://localhost:8090'}/chat`
    .replace(/\/+$/, '')

  const configured = (env.VITE_WS_CHAT_URL ?? 'ws').replace(/^\/+/, '')

  return `${base}/${configured}`
}

export function getNotificationSockJsEndpoint(): string {
  const base = (env.VITE_NOTIFICATION_URL ?? 'http://localhost:8087').replace(/\/+$/, '')
  const configured = (env.VITE_WS_NOTIFICATION_URL ?? '').trim()
  if (!configured) return `${base}/ws`
  if (/^https?:\/\//.test(configured)) return configured.replace(/\/+$/, '')
  if (/^wss?:\/\//.test(configured)) return configured.replace(/^ws/, 'http').replace(/\/+$/, '')
  return `${base}/${configured.replace(/^\/+/, '').replace(/\/+$/, '')}`
}

export function getChatWsUrls(): string[] {
  const baseRaw = (env.VITE_WS_CHAT_URL ?? env.VITE_CHAT_URL ?? 'http://localhost:8084').trim().replace(/\/+$/, '')
  const wsBase = baseRaw.replace(/^http/, 'ws')
  const baseHost = wsBase.replace(/\/ws(\/websocket)?$/, '')
  const custom = (env.VITE_WS_CHAT_URLS ?? '')
    .split(',')
    .map((value: string) => value.trim())
    .filter(Boolean)
    .map((value: string) => {
      if (/^wss?:\/\//.test(value)) return value
      if (/^https?:\/\//.test(value)) return value.replace(/^http/, 'ws')
      return `${baseHost}/${value.replace(/^\/+/, '')}`
    })
  const defaults = wsBase.endsWith('/ws')
    ? [wsBase, `${baseHost}/ws/websocket`, `${baseHost}/chat/ws`]
    : wsBase.endsWith('/ws/websocket')
      ? [wsBase, `${baseHost}/ws`, `${baseHost}/chat/ws`]
      : [`${baseHost}/ws`, `${baseHost}/ws/websocket`, `${baseHost}/chat/ws`]
  return Array.from(new Set([...custom, ...defaults].map((url) => url.replace(/\/+$/, ''))))
}
