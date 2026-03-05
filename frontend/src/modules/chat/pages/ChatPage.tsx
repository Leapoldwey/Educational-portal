import { PreservedLink } from '@/shared/components/PreservedLink'
import { useEffect, useMemo, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { getMyConversations, searchConversationsByTitle } from '@/modules/chat/api/chatApi'
import { useAuth } from '@/modules/auth/api/useAuth'

export function ChatPage() {
  const location = useLocation()
  const { user } = useAuth()
  const [searchTitle, setSearchTitle] = useState('')
  const [appliedSearchTitle, setAppliedSearchTitle] = useState('')

  const queryKey = useMemo(() => ['conversations', user?.id, appliedSearchTitle.trim()], [appliedSearchTitle, user?.id])
  const { data: conversations, isLoading, isError } = useQuery({
    queryKey,
    queryFn: () =>
      appliedSearchTitle.trim()
        ? searchConversationsByTitle(appliedSearchTitle.trim())
        : getMyConversations(),
    enabled: Boolean(user?.id),
  })

  useEffect(() => {
    const current = location.pathname + location.search
    sessionStorage.setItem('chat:return', current)
  }, [location.pathname, location.search])

  useEffect(() => {
    const timeout = window.setTimeout(() => {
      setAppliedSearchTitle(searchTitle)
    }, 350)
    return () => window.clearTimeout(timeout)
  }, [searchTitle])

  if (isLoading) {
    return (
      <div className="py-8">
        <h1 className="text-2xl font-bold text-gray-900 mb-6">Чаты</h1>
        <div className="text-gray-500">Загрузка...</div>
      </div>
    )
  }

  if (isError) {
    return (
      <div className="py-8">
        <h1 className="text-2xl font-bold text-gray-900 mb-6">Чаты</h1>
        <div className="text-red-600">
          Не удалось загрузить чаты. Убедитесь, что Chat Service (8084) запущен.
        </div>
      </div>
    )
  }

  const list = conversations?.content ?? []

  return (
    <div className="py-8">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-semibold text-gray-900">Чаты</h1>
        <div className="relative w-full max-w-sm">
          <input
            type="text"
            value={searchTitle}
            onChange={(e) => setSearchTitle(e.target.value)}
            placeholder="Поиск чата по названию"
            className="w-full px-4 py-2 rounded-full border border-gray-200 focus:outline-none focus:ring-2 focus:ring-blue-100"
          />
        </div>
      </div>
      {list.length === 0 ? (
        <p className="text-gray-600">У вас пока нет чатов.</p>
      ) : (
        <ul className="space-y-2">
          {list.map((c) => {
            const lastText =
              typeof c.lastMessage === 'string' ? c.lastMessage : (c.lastMessage?.content || '')
            const peerAvatar = (c.participants || []).find((p) => p.userId !== user?.id)?.avatarUrl
            return (
              <li key={c.id}>
                <PreservedLink
                  to={`/chat/${c.id}`}
                  className="flex items-center gap-4 bg-white border border-gray-200 rounded-2xl p-4 hover:shadow-sm transition-shadow"
                >
                  <div className="h-12 w-12 rounded-full bg-gray-100 overflow-hidden flex items-center justify-center text-gray-500">
                    {peerAvatar ? (
                      <img src={peerAvatar} alt="" className="h-full w-full object-cover" />
                    ) : (
                      c.title ? c.title.charAt(0).toUpperCase() : 'C'
                    )}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-medium text-gray-900 truncate">
                        {c.title || `Чат ${c.id.slice(0, 8)}`}
                      </span>
                      {c.unreadCount != null && c.unreadCount > 0 && (
                        <span className="text-xs bg-indigo-100 text-indigo-800 rounded-full px-2 py-0.5">
                          {c.unreadCount}
                        </span>
                      )}
                    </div>
                    <p className="text-sm text-gray-500 truncate mt-1">
                      {lastText || 'Нет сообщений'}
                    </p>
                  </div>
                </PreservedLink>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
