import { Link, useNavigate } from 'react-router-dom'
import { useEffect, useRef, useState } from 'react'
import { useAuth } from '@/modules/auth/api/useAuth'
import { ConfirmDialog } from '@/shared/components/ConfirmDialog'
import { getMyNotifications, markNotificationAsRead, type NotificationDto } from '@/modules/notification/api/notificationApi'
import { NotificationStompClient } from '@/modules/notification/api/notificationWs'

function stripHtmlToText(value?: string) {
  if (!value) return ''
  const parser = new DOMParser()
  const parsed = parser.parseFromString(value, 'text/html')
  return (parsed.body.textContent || '').replace(/\s+/g, ' ').trim()
}

function NotificationContent({ text }: { text: string }) {
  const urlRegex = /(https?:\/\/[^\s]+)/g
  const parts = text.split(urlRegex)
  return (
    <>
      {parts.map((part, index) => {
        if (part.match(urlRegex)) {
          return (
            <a key={index} href={part} target="_blank" rel="noopener noreferrer" className="text-blue-600 hover:underline">
              {part}
            </a>
          )
        }
        return <span key={index}>{part}</span>
      })}
    </>
  )
}

export function Header() {
  const { isAuthenticated, user, logout } = useAuth()
  const navigate = useNavigate()
  const [notifOpen, setNotifOpen] = useState(false)
  const [isLogoutConfirmOpen, setIsLogoutConfirmOpen] = useState(false)
  const [notifications, setNotifications] = useState<NotificationDto[]>([])
  const [isLoadingNotifications, setIsLoadingNotifications] = useState(false)
  const [selectedNotification, setSelectedNotification] = useState<NotificationDto | null>(null)
  const notifPopoverRef = useRef<HTMLDivElement | null>(null)
  const unreadCount = notifications.filter((item) => !(item.read ?? item.is_read ?? false)).length

  const handleLogout = () => {
    setIsLogoutConfirmOpen(true)
  }

  useEffect(() => {
    if (!isAuthenticated) {
      setNotifications([])
      return
    }
    void (async () => {
      try {
        const items = await getMyNotifications(0, 20)
        setNotifications(items)
      } catch {
        
      }
    })()
    const ws = new NotificationStompClient()
    void ws.connect((payload) => {
      const raw = payload as any
      const data = (raw?.data && typeof raw.data === 'object') ? raw.data : raw
      const item: NotificationDto = {
        id: data?.id || data?.notification_id || data?.notificationId || '',
        user_id: data?.user_id || data?.userId,
        title: data?.title || 'Уведомление',
        body: stripHtmlToText(data?.body || data?.message || data?.text || ''),
        message: data?.message,
        status: data?.status,
        created_at: data?.created_at || data?.createdAt,
        createdAt: data?.createdAt || data?.created_at,
        read: data?.read ?? data?.is_read ?? (typeof data?.status === 'string' ? data.status.toUpperCase() === 'READ' : false),
        is_read: data?.is_read ?? data?.read ?? (typeof data?.status === 'string' ? data.status.toUpperCase() === 'READ' : false),
      }
      if (!item.id) return
      setNotifications((prev) => [item, ...prev.filter((n) => n.id !== item.id)])
    }).catch(() => {
      
    })
    return () => ws.disconnect()
  }, [isAuthenticated])

  useEffect(() => {
    if (!notifOpen || !isAuthenticated) return
    void (async () => {
      try {
        setIsLoadingNotifications(true)
        const items = await getMyNotifications(0, 20)
        setNotifications(items)
      } finally {
        setIsLoadingNotifications(false)
      }
    })()
  }, [notifOpen, isAuthenticated])

  useEffect(() => {
    if (!notifOpen) return
    const onDocClick = (event: MouseEvent) => {
      const target = event.target as Node
      if (!notifPopoverRef.current?.contains(target)) {
        setNotifOpen(false)
      }
    }
    document.addEventListener('mousedown', onDocClick)
    return () => document.removeEventListener('mousedown', onDocClick)
  }, [notifOpen])

  return (
    <header className="relative z-20 bg-white shadow-sm">
      <nav className="container mx-auto px-4 py-4">
        <div className="flex flex-col md:flex-row md:justify-between md:items-center gap-4">
          <Link to="/" className="text-xl md:text-2xl font-bold text-blue-600">
            Образовательный портал
          </Link>
          
          <div className="flex flex-wrap items-center gap-3 text-sm md:text-base w-full md:w-auto">
            <Link to="/subjects" className="hover:text-blue-600">
              Предметы
            </Link>
            <Link to="/tutors" className="hover:text-blue-600">
              Преподаватели
            </Link>
            
            {isAuthenticated && (
              <>                
                
                {user?.roles?.some((r: string) => ['ROLE_ADMIN', 'ROLE_SUPERADMIN'].includes(r)) && (
                  <Link 
                    to="/admin" className="hover:text-blue-600">
                    Админ-панель
                  </Link>
                )}

                <Link to="/profile" className="hover:text-blue-600">
                  Мой профиль
                </Link>
                
                <div ref={notifPopoverRef} className="flex items-center gap-2 relative">
                  <Link
                    to="/chat"
                    className="p-2 rounded-full hover:bg-gray-100 text-gray-700"
                    aria-label="Чат"
                  >
                    <svg viewBox="0 0 24 24" className="h-5 w-5" fill="none" stroke="currentColor" strokeWidth="1.6">
                      <path d="M5 19l-1 4 4-1h10a4 4 0 004-4V7a4 4 0 00-4-4H6a4 4 0 00-4 4v6a4 4 0 003 3" />
                    </svg>
                  </Link>
                  <button
                    type="button"
                    onClick={() => setNotifOpen((v) => !v)}
                    className="relative p-2 rounded-full hover:bg-gray-100 text-gray-700"
                    aria-label="Уведомления"
                  >
                    <svg viewBox="0 0 24 24" className="h-5 w-5" fill="none" stroke="currentColor" strokeWidth="1.6">
                      <path d="M6 8a6 6 0 1112 0v5l2 2H4l2-2V8z" />
                      <path d="M9.5 19a2.5 2.5 0 005 0" />
                    </svg>
                    {unreadCount > 0 && (
                      <span className="absolute -right-0.5 -top-0.5 h-2.5 w-2.5 rounded-full bg-red-500" />
                    )}
                  </button>
                  {notifOpen && (
                    <div className="absolute right-0 top-10 w-72 bg-white border border-gray-200 rounded-lg shadow-lg p-3 z-50">
                      <div className="text-sm font-semibold mb-2">Уведомления</div>
                      {isLoadingNotifications ? (
                        <div className="text-sm text-gray-500">Загрузка...</div>
                      ) : notifications.length === 0 ? (
                        <div className="text-sm text-gray-500">Пока уведомлений нет</div>
                      ) : (
                        <div className="space-y-2 max-h-72 overflow-y-auto">
                          {notifications.map((item) => {
                            const bodyText = stripHtmlToText(item.body || item.message || '')
                            const preview = bodyText.slice(0, 120)
                            const createdAtText = item.createdAt || item.created_at
                            const isRead = item.read ?? item.is_read ?? false
                            return (
                              <button
                                key={item.id}
                                type="button"
                                className={`w-full text-left border rounded-lg p-2 text-xs ${
                                  isRead ? 'border-gray-200 bg-white text-gray-600' : 'border-blue-100 bg-blue-50 text-gray-800'
                                }`}
                                onClick={async () => {
                                  await markNotificationAsRead(item.id)
                                  setNotifications((prev) =>
                                    prev.map((n) =>
                                      n.id === item.id ? { ...n, read: true, is_read: true } : n,
                                    ),
                                  )
                                  setSelectedNotification({ ...item, body: bodyText, message: bodyText, read: true, is_read: true })
                                }}
                              >
                                <div className="font-medium">{item.title || 'Уведомление'}</div>
                                {preview && <div className="mt-1 text-[11px] opacity-90">{preview}</div>}
                                {createdAtText && <div className="mt-1 text-[10px] opacity-70">{createdAtText}</div>}
                              </button>
                            )
                          })}
                        </div>
                      )}
                    </div>
                  )}
                </div>
                <div className="ml-auto flex items-center gap-3">
                  <span className="text-sm text-gray-600">
                    {user?.email?.split('@')[0]}
                  </span>
                  <button
                    onClick={handleLogout}
                    className="px-3 py-1 bg-blue-50 text-blue-700 rounded hover:bg-blue-100"
                  >
                    Выйти
                  </button>
                </div>
              </>
            )}
            
            {!isAuthenticated && (
              <>
                <Link to="/login" className="hover:text-blue-600">
                  Войти
                </Link>
                <Link 
                  to="/register" 
                  className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700"
                >
                  Регистрация
                </Link>
              </>
            )}
          </div>
        </div>
      </nav>
      <ConfirmDialog
        open={isLogoutConfirmOpen}
        title="Подтверждение выхода"
        message="Вы уверены, что хотите выйти из аккаунта?"
        confirmText="Выйти"
        cancelText="Остаться"
        onCancel={() => setIsLogoutConfirmOpen(false)}
        onConfirm={() => {
          setIsLogoutConfirmOpen(false)
          logout()
          navigate('/login', { replace: true, state: { from: { pathname: '/' } } })
        }}
      />
      {selectedNotification && (
        <div className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4" onClick={(e) => {
          if (e.target === e.currentTarget) setSelectedNotification(null)
        }}>
          <div className="w-full max-w-2xl bg-white rounded-xl shadow-xl p-5 max-h-[80vh] overflow-hidden flex flex-col" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-start justify-between gap-3">
              <h3 className="text-lg font-semibold text-gray-900">{selectedNotification.title || 'Уведомление'}</h3>
              <button
                type="button"
                className="px-2 py-1 text-sm rounded border border-gray-200 hover:bg-gray-50"
                onClick={() => setSelectedNotification(null)}
              >
                Закрыть
              </button>
            </div>
            <div className="mt-2 text-xs text-gray-500">{selectedNotification.createdAt || selectedNotification.created_at}</div>
            <div className="mt-4 overflow-y-auto text-sm text-gray-700 whitespace-pre-wrap leading-6">
              <NotificationContent text={stripHtmlToText(selectedNotification.body || selectedNotification.message || '') || 'Пустое уведомление'} />
            </div>
          </div>
        </div>
      )}
    </header>
  )
}