import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { usePreservedBack } from '@/shared/hooks/usePreservedBack'
import {
  getConversation,
  getMessages,
  searchMessagesByText,
  initChatAttachment,
  completeChatAttachment,
  deleteMessageForEveryone,
  renameConversation,
  deleteConversationForAll,
} from '@/modules/chat/api/chatApi'
import { useAuth } from '@/modules/auth/api/useAuth'
import { uploadFileToUrl } from '@/shared/utils/uploadFileToUrl'
import { useEffect, useMemo, useRef, useState } from 'react'
import { ChatStompClient } from '@/modules/chat/api/chatWs'
import { ConfirmDialog } from '@/shared/components/ConfirmDialog'

export function ChatConversationPage() {
  const { id } = useParams<{ id: string }>()
  const goBack = usePreservedBack('/chat', 'chat:return')
  const { user } = useAuth()
  const [searchText, setSearchText] = useState('')
  const [appliedSearchText, setAppliedSearchText] = useState('')
  const [messageText, setMessageText] = useState('')
  const [isUploading, setIsUploading] = useState(false)
  const [isSending, setIsSending] = useState(false)
  const [uploadError, setUploadError] = useState<string | null>(null)
  const [renameValue, setRenameValue] = useState('')
  const [attachments, setAttachments] = useState<
    Array<{ attachmentId: string; filename: string; size: number; progress: number; status: 'UPLOADING' | 'VERIFIED' }>
  >([])
  const [sendError, setSendError] = useState<string | null>(null)
  const [isDeleteConversationConfirmOpen, setIsDeleteConversationConfirmOpen] = useState(false)
  const [locallyDeletedMessageIds, setLocallyDeletedMessageIds] = useState<Record<string, true>>({})
  const [typingUserIds, setTypingUserIds] = useState<Record<string, number>>({})
  const [readByOthers, setReadByOthers] = useState<Record<string, true>>({})
  const wsRef = useRef<ChatStompClient | null>(null)
  const typingStopTimerRef = useRef<number | null>(null)
  const sentReadForMessageIdsRef = useRef<Record<string, true>>({})
  const messagesContainerRef = useRef<HTMLDivElement | null>(null)
  const { data: conversation } = useQuery({
    queryKey: ['conversation', user?.id, id],
    queryFn: () => getConversation(id || ''),
    enabled: !!id && !!user?.id,
  })
  const { data: messagesPage, isLoading, refetch } = useQuery({
    queryKey: ['messages', user?.id, id, appliedSearchText],
    queryFn: () =>
      appliedSearchText.trim()
        ? searchMessagesByText(id || '', appliedSearchText.trim(), 0, 20)
        : getMessages(id || ''),
    enabled: !!id && !!user?.id,
  })
  const messages = useMemo(() => {
    const list = messagesPage?.content ?? []
    return [...list]
      .map((m) => ({
        ...m,
        deleted: m.deleted || !!locallyDeletedMessageIds[m.id],
      }))
      .sort((a, b) => new Date(a.createdAt || 0).getTime() - new Date(b.createdAt || 0).getTime())
  }, [locallyDeletedMessageIds, messagesPage?.content])

  const typingText = useMemo(() => {
    const now = Date.now()
    const activeOtherUsers = Object.entries(typingUserIds)
      .filter(([userId, until]) => userId !== user?.id && until > now)
      .map(([userId]) => userId)
    if (activeOtherUsers.length === 0) return ''
    if (activeOtherUsers.length === 1) return 'Собеседник печатает...'
    return 'Пользователи печатают...'
  }, [typingUserIds, user?.id])

  const participantsByUserId = useMemo(() => {
    const map = new Map<string, { avatarUrl?: string; displayName?: string }>()
    ;(conversation?.participants || []).forEach((participant) => {
      map.set(participant.userId, { avatarUrl: participant.avatarUrl, displayName: participant.displayName })
    })
    return map
  }, [conversation?.participants])

  const unwrapWsPayload = (payload: unknown) => {
    if (!payload || typeof payload !== 'object') return payload
    const typed = payload as Record<string, unknown>
    if (typed.data && typeof typed.data === 'object') return typed.data
    return payload
  }

  useEffect(() => {
    const element = messagesContainerRef.current
    if (!element) return
    element.scrollTop = element.scrollHeight
  }, [messages.length])

  useEffect(() => {
    const handler = (event: Event) => {
      const custom = event as CustomEvent<{ type?: string; data?: { id?: string; conversation_id?: string } }>
      const detail = custom.detail
      if (!detail || detail.type !== 'MESSAGE_DELETED') return
      if (!id || detail.data?.conversation_id !== id) return
      const messageId = detail.data?.id
      if (!messageId) return
      setLocallyDeletedMessageIds((prev) => ({ ...prev, [messageId]: true }))
    }
    window.addEventListener('chat:ws-event', handler as EventListener)
    return () => window.removeEventListener('chat:ws-event', handler as EventListener)
  }, [id])

  const formatTime = (value?: string) => {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value
    return new Intl.DateTimeFormat('ru-RU', { hour: '2-digit', minute: '2-digit' }).format(date)
  }

  const handleRenameConversation = async () => {
    if (!id || !renameValue.trim()) return
    await renameConversation(id, { new_title: renameValue.trim() })
    setRenameValue('')
    window.location.reload()
  }

  const handleUploadAttachment = async (file: File) => {
    if (!id) return
    setUploadError(null)
    setIsUploading(true)
    try {
      const init = await initChatAttachment(id, {
        filename: file.name,
        content_type: file.type || 'application/octet-stream',
        size: file.size,
      })
      const attachmentId = init.attachment_id
      setAttachments((prev) => [
        ...prev,
        { attachmentId, filename: file.name, size: file.size, progress: 0, status: 'UPLOADING' },
      ])
      await uploadFileToUrl(init.upload_url, file, (percent) => {
        setAttachments((prev) =>
          prev.map((item) =>
            item.attachmentId === attachmentId
              ? { ...item, progress: percent, status: 'UPLOADING' }
              : item,
          ),
        )
      })
      await completeChatAttachment(id, { attachment_id: attachmentId, size: file.size })
      setAttachments((prev) =>
        prev.map((item) =>
          item.attachmentId === attachmentId
            ? { ...item, status: 'VERIFIED', progress: 100 }
            : item,
        ),
      )
    } catch (error) {
      setUploadError(error instanceof Error ? error.message : 'Ошибка загрузки файла')
    } finally {
      setIsUploading(false)
    }
  }

  const allAttachmentsVerified = attachments.every((attachment) => attachment.status === 'VERIFIED')
  const hasText = messageText.trim().length > 0
  const hasVerifiedAttachments = attachments.length > 0 && allAttachmentsVerified
  const canSend = !isUploading && !isSending && (hasText || hasVerifiedAttachments) && (attachments.length === 0 || allAttachmentsVerified)

  const handleSendMessage = async () => {
    if (!id || !canSend) return
    try {
      setSendError(null)
      setIsSending(true)
      const tempId = `tmp-${Date.now()}`
      await wsRef.current?.sendMessage({
        conversation_id: id,
        conversationId: id,
        content: messageText.trim(),
        text: messageText.trim(),
        attachment_keys: attachments.map((item) => item.attachmentId),
        attachment_ids: attachments.map((item) => item.attachmentId),
        attachmentIds: attachments.map((item) => item.attachmentId),
        temp_id: tempId,
        tempId,
      })
      await wsRef.current?.sendTyping({
        convId: id,
        conversationId: id,
        conversation_id: id,
        typing: false,
        isTyping: false,
      })
      setMessageText('')
      setAttachments([])
      window.setTimeout(() => {
        void refetch()
      }, 250)
    } catch (error) {
      setSendError(error instanceof Error ? error.message : 'Не удалось отправить сообщение')
    } finally {
      setIsSending(false)
    }
  }

  const handleDeleteMessage = async (messageId: string) => {
    if (!id) return
    await deleteMessageForEveryone(id, messageId)
    setLocallyDeletedMessageIds((prev) => ({ ...prev, [messageId]: true }))
  }

  const handleDeleteConversationForAll = async () => {
    if (!id) return
    await deleteConversationForAll(id)
    goBack()
  }

  useEffect(() => {
    if (!id) return
    sentReadForMessageIdsRef.current = {}
    try {
      const raw = localStorage.getItem(`chat:read:${id}`)
      const parsed = raw ? (JSON.parse(raw) as Record<string, true>) : {}
      setReadByOthers(parsed || {})
    } catch {
      setReadByOthers({})
    }
    setTypingUserIds({})
    const client = new ChatStompClient(
      id,
      () => {
        void refetch()
      },
      () => {
        void refetch()
      },
      (payload) => {
        const raw = unwrapWsPayload(payload) as { userId?: string; user_id?: string; typing?: boolean }
        const typingPayload = raw || {}
        const typingUserId =
          typingPayload.userId ||
          typingPayload.user_id ||
          (typingPayload as { fromUserId?: string }).fromUserId ||
          '__remote__'
        setTypingUserIds((prev) => {
          const next = { ...prev }
          if (typingPayload.typing ?? (typingPayload as { isTyping?: boolean }).isTyping) {
            next[typingUserId] = Date.now() + 3500
          } else {
            delete next[typingUserId]
          }
          return next
        })
      },
      (payload) => {
        const raw = unwrapWsPayload(payload) as { userId?: string; user_id?: string; messageId?: string; message_id?: string }
        const readPayload = raw || {}
        const messageId = readPayload.messageId || readPayload.message_id
        const readerId = readPayload.userId || readPayload.user_id
        if (!messageId || !readerId || readerId === user?.id) return
        setReadByOthers((prev) => {
          const next: Record<string, true> = { ...prev }
          next[messageId] = true
          if (id) localStorage.setItem(`chat:read:${id}`, JSON.stringify(next))
          return next
        })
      },
    )
    wsRef.current = client
    void client.connect().catch((error) => {
      setSendError(error instanceof Error ? error.message : 'Не удалось подключиться к чату')
    })
    return () => {
      if (typingStopTimerRef.current) {
        window.clearTimeout(typingStopTimerRef.current)
      }
      client.disconnect()
      wsRef.current = null
    }
  }, [id, refetch, user?.id])

  useEffect(() => {
    if (!id || !user?.id || messages.length === 0 || !wsRef.current?.isConnected) return
    const unreadForeignMessages = messages.filter((m) => m.fromUserId !== user.id && !m.deleted)
    unreadForeignMessages.forEach((message) => {
      if (sentReadForMessageIdsRef.current[message.id]) return
      sentReadForMessageIdsRef.current[message.id] = true
      void wsRef.current?.sendRead({
        convId: id,
        conversationId: id,
        conversation_id: id,
        messageId: message.id,
        message_id: message.id,
      })
    })
  }, [id, messages, user?.id])

  return (
    <div className="h-[calc(100vh-220px)] min-h-[520px] flex flex-col overflow-hidden">
      <button onClick={goBack} className="text-indigo-600 hover:underline">Назад к чатам</button>

      <div className="mt-4 bg-white border border-gray-200 rounded-2xl overflow-hidden flex-1 min-h-0 flex flex-col">
        <div className="flex items-center justify-between px-5 py-4 border-b border-gray-100">
          <div>
            <div className="text-lg font-semibold text-gray-900">
              {conversation?.title || 'Чат'}
            </div>
            <div className="text-sm text-gray-500">
              {conversation?.type || 'DIRECT'}
            </div>
          </div>
          <div className="text-xs text-gray-400">ID: {id}</div>
        </div>

        <div className="px-5 py-3 border-b border-gray-100 bg-white flex flex-col md:flex-row md:items-center gap-2">
          <input
            type="text"
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            placeholder="Поиск сообщения по тексту"
            className="flex-1 px-3 py-2 rounded-xl border border-gray-200 text-sm"
          />
          <button
            type="button"
            onClick={() => setAppliedSearchText(searchText.trim())}
            className="px-3 py-2 text-sm rounded-xl border border-gray-200 hover:bg-gray-50"
          >
            Найти
          </button>
          <button
            type="button"
            onClick={() => {
              setSearchText('')
              setAppliedSearchText('')
            }}
            className="px-3 py-2 text-sm rounded-xl border border-gray-200 hover:bg-gray-50"
          >
            Сброс
          </button>
          {conversation?.type !== 'DIRECT' && (
            <>
              <input
                type="text"
                value={renameValue}
                onChange={(e) => setRenameValue(e.target.value)}
                placeholder="Новое название чата"
                className="flex-1 px-3 py-2 rounded-xl border border-gray-200 text-sm"
              />
              <button
                onClick={handleRenameConversation}
                className="px-3 py-2 text-sm rounded-xl border border-gray-200 hover:bg-gray-50"
              >
                Переименовать
              </button>
            </>
          )}
          <button
            onClick={() => setIsDeleteConversationConfirmOpen(true)}
            className="px-3 py-2 text-sm rounded-xl bg-red-50 text-red-700 border border-red-100 hover:bg-red-100"
          >
            Удалить для всех
          </button>
        </div>

        <div ref={messagesContainerRef} className="p-5 flex-1 min-h-0 overflow-y-auto space-y-3 bg-gray-50">
          {isLoading && <div className="text-gray-500">Загрузка сообщений...</div>}
          {!isLoading && messages.length === 0 && (
            <div className="text-gray-500">Сообщений пока нет.</div>
          )}
          {messages.map((m) => {
            const isMine = m.fromUserId === user?.id
            return (
              <div key={m.id} className={`flex ${isMine ? 'justify-end' : 'justify-start'}`}>
                <div
                  className={`max-w-[80%] rounded-2xl px-4 py-2 text-sm ${
                    isMine ? 'bg-blue-600 text-white' : 'bg-white border border-gray-200 text-gray-800'
                  }`}
                >
                  {!isMine && (
                    <div className="mb-2 flex items-center gap-2">
                      <div className="h-5 w-5 rounded-full bg-gray-100 overflow-hidden flex items-center justify-center text-[10px] text-gray-500">
                        {participantsByUserId.get(m.fromUserId)?.avatarUrl ? (
                          <img src={participantsByUserId.get(m.fromUserId)?.avatarUrl} alt="" className="h-full w-full object-cover" />
                        ) : (
                          (participantsByUserId.get(m.fromUserId)?.displayName || 'U').charAt(0).toUpperCase()
                        )}
                      </div>
                      <span className="text-[10px] text-gray-500">
                        {participantsByUserId.get(m.fromUserId)?.displayName || m.fromUserId}
                      </span>
                    </div>
                  )}
                  <div>{m.deleted ? 'Сообщение было удалено' : m.content}</div>
                  {!m.deleted && m.attachments && m.attachments.length > 0 && (
                    <div className="mt-2 space-y-1">
                      {m.attachments.map((file) => (
                        <a
                          key={`${m.id}-${file.key}`}
                          href={file.url}
                          target="_blank"
                          rel="noreferrer"
                          className={`block text-xs underline ${isMine ? 'text-blue-100' : 'text-blue-600'}`}
                        >
                          {file.filename || 'Вложение'}
                        </a>
                      ))}
                    </div>
                  )}
                  <div className={`text-[10px] mt-1 ${isMine ? 'text-blue-100' : 'text-gray-400'}`}>
                    {formatTime(m.createdAt)}
                    {isMine && (
                      <span className="ml-2">{readByOthers[m.id] ? '✓✓' : '✓'}</span>
                    )}
                  </div>
                  {!m.deleted && isMine && (
                    <button
                      type="button"
                      onClick={() => handleDeleteMessage(m.id)}
                      className={`mt-2 text-[10px] underline ${isMine ? 'text-blue-100' : 'text-gray-500'}`}
                    >
                      Удалить для всех
                    </button>
                  )}
                </div>
              </div>
            )
          })}
        </div>

        <div className="px-4 py-3 border-t border-gray-100 bg-white">
          <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
            <input
              type="text"
              value={messageText}
              onChange={(e) => {
                const value = e.target.value
                setMessageText(value)
                if (!id) return
                const hasTextInInput = value.trim().length > 0
                void wsRef.current?.sendTyping({
                  convId: id,
                  conversationId: id,
                  conversation_id: id,
                  typing: hasTextInInput,
                  isTyping: hasTextInInput,
                })
                if (typingStopTimerRef.current) {
                  window.clearTimeout(typingStopTimerRef.current)
                }
                if (hasTextInInput) {
                  typingStopTimerRef.current = window.setTimeout(() => {
                    void wsRef.current?.sendTyping({
                      convId: id,
                      conversationId: id,
                      conversation_id: id,
                      typing: false,
                      isTyping: false,
                    })
                  }, 1200)
                }
              }}
              placeholder="Сообщение..."
              className="flex-1 px-4 py-2 rounded-full border border-gray-200 focus:outline-none focus:ring-2 focus:ring-blue-100"
            />
            <label className="px-4 py-2 rounded-full border border-gray-200 hover:bg-gray-50 text-sm cursor-pointer text-center">
              Файл
              <input
                type="file"
                className="hidden"
                onChange={(event) => {
                  const selectedFile = event.target.files?.[0]
                  if (!selectedFile) return
                  void handleUploadAttachment(selectedFile)
                  event.currentTarget.value = ''
                }}
              />
            </label>
            <button
              type="button"
              disabled={!canSend}
              onClick={() => void handleSendMessage()}
              className="px-4 py-2 rounded-full bg-blue-600 text-white hover:bg-blue-700"
            >
              Отправить
            </button>
          </div>
          {attachments.length > 0 && (
            <div className="mt-3 space-y-2">
              {attachments.map((item) => (
                <div key={item.attachmentId} className="rounded-xl border border-gray-200 p-2 text-xs">
                  <div className="flex justify-between gap-2">
                    <span className="truncate">{item.filename}</span>
                    <span>{item.status === 'VERIFIED' ? 'Готово' : `${item.progress}%`}</span>
                  </div>
                  <div className="mt-1 h-1.5 rounded bg-gray-100 overflow-hidden">
                    <div className="h-full bg-blue-600" style={{ width: `${item.progress}%` }} />
                  </div>
                </div>
              ))}
            </div>
          )}
          {uploadError && (
            <div className="text-xs text-red-600 mt-2">{uploadError}</div>
          )}
          {sendError && (
            <div className="text-xs text-red-600 mt-1">{sendError}</div>
          )}
          {typingText && (
            <div className="text-xs text-gray-500 mt-1">{typingText}</div>
          )}
          <div className="text-xs text-gray-400 mt-2">
            При загрузке файла кнопка временно блокируется.
          </div>
        </div>
      </div>
      <ConfirmDialog
        open={isDeleteConversationConfirmOpen}
        title="Удаление чата"
        message="Удалить чат для всех участников?"
        confirmText="Удалить"
        cancelText="Отмена"
        danger
        onCancel={() => setIsDeleteConversationConfirmOpen(false)}
        onConfirm={() => {
          setIsDeleteConversationConfirmOpen(false)
          void handleDeleteConversationForAll()
        }}
      />
    </div>
  )
}
