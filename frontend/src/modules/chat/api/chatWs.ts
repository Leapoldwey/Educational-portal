import { getChatSockJsEndpoint } from '@/shared/api/config'
import { getAccessToken } from '@/modules/auth/utils/tokenStorage'

type MessageHandler = (payload: unknown) => void
type AckHandler = (payload: unknown) => void
type TypingHandler = (payload: unknown) => void
type ReadHandler = (payload: unknown) => void
type StompClientLike = {
  connect: (
    headers: Record<string, string>,
    onConnect: () => void,
    onError: (error: unknown) => void,
  ) => void
  subscribe: (destination: string, callback: (message: { body: string }) => void) => { unsubscribe: () => void }
  send: (destination: string, headers: Record<string, string>, body?: string) => void
  disconnect: (callback?: () => void) => void
  connected?: boolean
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

export class ChatStompClient {
  private client: StompClientLike | null = null
  private subscriptions: Array<{ unsubscribe: () => void }> = []
  private connected = false
  private connectionPromise: Promise<void> | null = null
  private readonly conversationId: string
  private readonly onMessage: MessageHandler
  private readonly onAck?: AckHandler
  private readonly onTyping?: TypingHandler
  private readonly onRead?: ReadHandler

  get isConnected() {
    return this.connected && this.client?.connected === true
  }

  constructor(
    conversationId: string,
    onMessage: MessageHandler,
    onAck?: AckHandler,
    onTyping?: TypingHandler,
    onRead?: ReadHandler,
  ) {
    this.conversationId = conversationId
    this.onMessage = onMessage
    this.onAck = onAck
    this.onTyping = onTyping
    this.onRead = onRead
  }

  connect() {
    if (this.connected && this.client?.connected) return Promise.resolve()
    if (this.connectionPromise) return this.connectionPromise
    this.connectionPromise = this.connectSockJsStomp()
    return this.connectionPromise
  }

  private connectSockJsStomp(): Promise<void> {
    return new Promise(async (resolve, reject) => {
      try {
        await ensureStompScriptsLoaded()
        const token = getAccessToken()
        const endpoint = getChatSockJsEndpoint()
        const SockJS = (window as unknown as { SockJS?: new (url: string) => unknown }).SockJS
        const Stomp = (window as unknown as { Stomp?: { over: (socket: unknown) => StompClientLike } }).Stomp
        if (!SockJS || !Stomp) {
          reject(new Error('Не удалось инициализировать SockJS/STOMP'))
          return
        }

        const socket = new SockJS(endpoint)
        const client = Stomp.over(socket)
        client.debug = () => undefined
        this.client = client

        client.connect(
          token ? { Authorization: `Bearer ${token}` } : {},
          () => {
            this.connected = true
            this.subscriptions.push(
              client.subscribe(`/topic/conversation.${this.conversationId}`, (message) => {
                try {
                  const payload = JSON.parse(message.body)
                  this.onMessage(payload)
                  if (
                    payload &&
                    typeof payload === 'object' &&
                    'type' in payload &&
                    (payload as { type?: string }).type === 'MESSAGE_DELETED'
                  ) {
                    window.dispatchEvent(new CustomEvent('chat:ws-event', { detail: payload }))
                  }
                } catch {
                  
                }
              }),
            )
            this.subscriptions.push(
              client.subscribe('/user/queue/ack', (message) => {
                try {
                  this.onAck?.(JSON.parse(message.body))
                } catch {
                  
                }
              }),
            )
            this.subscriptions.push(
              client.subscribe(`/topic/conversation.${this.conversationId}.typing`, (message) => {
                try {
                  const payload = JSON.parse(message.body)
                  this.onTyping?.(payload)
                } catch {
                  
                }
              }),
            )
            this.subscriptions.push(
              client.subscribe(`/topic/conversation.${this.conversationId}.read`, (message) => {
                try {
                  const payload = JSON.parse(message.body)
                  this.onRead?.(payload)
                } catch {
                  
                }
              }),
            )
            resolve()
          },
          () => {
            this.connected = false
            this.client = null
            this.connectionPromise = null
            reject(new Error(`WebSocket connection failed: ${endpoint}`))
          },
        )
      } catch (error) {
        this.connected = false
        this.client = null
        this.connectionPromise = null
        reject(error instanceof Error ? error : new Error('Ошибка подключения чата'))
      }
    })
  }

  async sendMessage(payload: Record<string, unknown>) {
    if (!this.connected || !this.client?.connected) {
      await this.connect()
    }
    if (!this.client || !this.connected || !this.client.connected) {
      throw new Error('STOMP not connected')
    }
    this.client.send('/app/chat.sendMessage', {}, JSON.stringify(payload))
  }

  async sendTyping(payload: Record<string, unknown>) {
    if (!this.connected || !this.client?.connected) {
      await this.connect()
    }
    if (!this.client || !this.connected || !this.client.connected) {
      throw new Error('STOMP not connected')
    }
    this.client.send('/app/chat.typing', {}, JSON.stringify(payload))
  }

  async sendRead(payload: Record<string, unknown>) {
    if (!this.connected || !this.client?.connected) {
      await this.connect()
    }
    if (!this.client || !this.connected || !this.client.connected) {
      throw new Error('STOMP not connected')
    }
    this.client.send('/app/chat.read', {}, JSON.stringify(payload))
  }

  disconnect() {
    this.subscriptions.forEach((subscription) => {
      try {
        subscription.unsubscribe()
      } catch {
        
      }
    })
    this.subscriptions = []
    if (this.client) {
      this.client.disconnect()
    }
    this.connected = false
    this.connectionPromise = null
    this.client = null
  }
}
