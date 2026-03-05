import { getNotificationSockJsEndpoint } from '@/shared/api/config'
import { getAccessToken } from '@/modules/auth/utils/tokenStorage'

type StompClientLike = {
  connect: (
    headers: Record<string, string>,
    onConnect: () => void,
    onError: (error: unknown) => void,
  ) => void
  subscribe: (destination: string, callback: (message: { body: string }) => void) => { unsubscribe: () => void }
  disconnect: (callback?: () => void) => void
  debug?: (message: string) => void
}

let scriptsReadyPromise: Promise<void> | null = null

function loadScript(src: string): Promise<void> {
  return new Promise((resolve, reject) => {
    const existing = document.querySelector(`script[src="${src}"]`) as HTMLScriptElement | null
    if (existing) {
      if (existing.dataset.loaded === 'true') return resolve()
      existing.addEventListener('load', () => resolve(), { once: true })
      existing.addEventListener('error', () => reject(new Error(`Failed to load script: ${src}`)), { once: true })
      return
    }
    const script = document.createElement('script')
    script.src = src
    script.async = true
    script.addEventListener('load', () => {
      script.dataset.loaded = 'true'
      resolve()
    })
    script.addEventListener('error', () => reject(new Error(`Failed to load script: ${src}`)))
    document.head.appendChild(script)
  })
}

async function ensureStompScriptsLoaded() {
  if (!scriptsReadyPromise) {
    scriptsReadyPromise = (async () => {
      await loadScript('https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js')
      await loadScript('https://cdn.jsdelivr.net/npm/stompjs@2.3.3/lib/stomp.min.js')
    })()
  }
  await scriptsReadyPromise
}

export class NotificationStompClient {
  private client: StompClientLike | null = null
  private subscriptions: Array<{ unsubscribe: () => void }> = []

  async connect(onNotification: (payload: unknown) => void) {
    await ensureStompScriptsLoaded()
    const token = getAccessToken()
    const endpoint = getNotificationSockJsEndpoint()
    const SockJS = (window as unknown as { SockJS?: new (url: string) => unknown }).SockJS
    const Stomp = (window as unknown as { Stomp?: { over: (socket: unknown) => StompClientLike } }).Stomp
    if (!SockJS || !Stomp) throw new Error('Не удалось инициализировать SockJS/STOMP для уведомлений')
    const socket = new SockJS(endpoint)
    const client = Stomp.over(socket)
    client.debug = () => undefined
    this.client = client
    await new Promise<void>((resolve, reject) => {
      client.connect(
        token ? { Authorization: `Bearer ${token}` } : {},
        () => {
          this.subscriptions.push(
            client.subscribe('/user/queue/notifications', (message) => {
              try {
                onNotification(JSON.parse(message.body))
              } catch {
                onNotification(message.body)
              }
            }),
          )
          resolve()
        },
        () => reject(new Error(`WebSocket connection failed: ${endpoint}`)),
      )
    })
  }

  disconnect() {
    this.subscriptions.forEach((subscription) => {
      try {
        subscription.unsubscribe()
      } catch {
        
      }
    })
    this.subscriptions = []
    this.client?.disconnect()
    this.client = null
  }
}

