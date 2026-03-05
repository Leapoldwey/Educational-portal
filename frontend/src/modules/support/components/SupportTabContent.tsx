import { useState, useEffect } from 'react'
import { useAuth } from '@/modules/auth/api/useAuth'
import {
  createTicket,
  getMyTickets,
  getAllTickets,
  getTicketsByUserId,
  getOpenTickets,
  getMyInProgressTickets,
  getTicketMessages,
  sendTicketMessage,
  takeTicket,
  closeTicket,
  type TicketDto,
  type PageTicketDto,
  type MessageDto,
  type PageMessageDto,
} from '@/modules/support/api/supportApi'
import { Pagination } from '@/shared/components/Pagination'
import { formatDateTime } from '@/shared/utils/formatters'

const PAGE_SIZE = 10
const MESSAGES_PAGE_SIZE = 50

function isAdminRole(roles: string[] | undefined): boolean {
  return Boolean(roles?.includes('ROLE_ADMIN') || roles?.includes('ROLE_SUPERADMIN'))
}

function isStudentOrTutor(roles: string[] | undefined): boolean {
  return Boolean(roles?.includes('ROLE_STUDENT') || roles?.includes('ROLE_TUTOR'))
}

export function SupportTabContent() {
  const { user } = useAuth()
  const [view, setView] = useState<'list' | 'create' | 'thread' | 'open' | 'inprogress'>('list')
  const [selectedTicketId, setSelectedTicketId] = useState<string | null>(null)
  const [subject, setSubject] = useState('')
  const [message, setMessage] = useState('')
  const [createError, setCreateError] = useState<string | null>(null)
  const [createSending, setCreateSending] = useState(false)
  const [myTicketsPage, setMyTicketsPage] = useState<PageTicketDto | null>(null)
  const [myTicketsPageNum, setMyTicketsPageNum] = useState(0)
  const [allTicketsPage, setAllTicketsPage] = useState<PageTicketDto | null>(null)
  const [allTicketsPageNum, setAllTicketsPageNum] = useState(0)
  const [openTicketsPage, setOpenTicketsPage] = useState<PageTicketDto | null>(null)
  const [openTicketsPageNum, setOpenTicketsPageNum] = useState(0)
  const [inProgressPage, setInProgressPage] = useState<PageTicketDto | null>(null)
  const [inProgressPageNum, setInProgressPageNum] = useState(0)
  const [userIdSearch, setUserIdSearch] = useState('')
  const [userTicketsPage, setUserTicketsPage] = useState<PageTicketDto | null>(null)
  const [userTicketsPageNum, setUserTicketsPageNum] = useState(0)
  const [searchUserId, setSearchUserId] = useState('')
  const [messages, setMessages] = useState<PageMessageDto | null>(null)
  const [messagesPageNum, setMessagesPageNum] = useState(0)
  const [newMessageContent, setNewMessageContent] = useState('')
  const [sendingMessage, setSendingMessage] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [closeSuccess, setCloseSuccess] = useState(false)

  const isAdmin = isAdminRole(user?.roles)
  const isStudentTutor = isStudentOrTutor(user?.roles)

  useEffect(() => {
    if (!isStudentTutor) return
    setLoading(true)
    getMyTickets(myTicketsPageNum, PAGE_SIZE)
      .then(setMyTicketsPage)
      .catch(() => setMyTicketsPage(null))
      .finally(() => setLoading(false))
  }, [isStudentTutor, myTicketsPageNum])

  useEffect(() => {
    if (!isAdmin) return
    setLoading(true)
    getAllTickets(allTicketsPageNum, PAGE_SIZE)
      .then(setAllTicketsPage)
      .catch(() => setAllTicketsPage(null))
      .finally(() => setLoading(false))
  }, [isAdmin, allTicketsPageNum])

  useEffect(() => {
    if (!isAdmin) return
    setLoading(true)
    getOpenTickets(openTicketsPageNum, PAGE_SIZE)
      .then(setOpenTicketsPage)
      .catch(() => setOpenTicketsPage(null))
      .finally(() => setLoading(false))
  }, [isAdmin, openTicketsPageNum])

  useEffect(() => {
    if (!isAdmin) return
    setLoading(true)
    getMyInProgressTickets(inProgressPageNum, PAGE_SIZE)
      .then(setInProgressPage)
      .catch(() => setInProgressPage(null))
      .finally(() => setLoading(false))
  }, [isAdmin, inProgressPageNum])

  useEffect(() => {
    if (!isAdmin || !searchUserId.trim()) return
    setLoading(true)
    getTicketsByUserId(searchUserId.trim(), userTicketsPageNum, PAGE_SIZE)
      .then(setUserTicketsPage)
      .catch(() => setUserTicketsPage(null))
      .finally(() => setLoading(false))
  }, [isAdmin, searchUserId, userTicketsPageNum])

  useEffect(() => {
    if (!selectedTicketId) return
    getTicketMessages(selectedTicketId, messagesPageNum, MESSAGES_PAGE_SIZE)
      .then(setMessages)
      .catch(() => setMessages(null))
  }, [selectedTicketId, messagesPageNum])

  const handleCreateTicket = async (e: React.FormEvent) => {
    e.preventDefault()
    setCreateError(null)
    if (!subject.trim() || !message.trim()) {
      setCreateError('Заполните тему и сообщение')
      return
    }
    setCreateSending(true)
    try {
      await createTicket({ subject: subject.trim(), message: message.trim() })
      setSubject('')
      setMessage('')
      setView('list')
      if (isStudentTutor) {
        const data = await getMyTickets(0, PAGE_SIZE)
        setMyTicketsPage(data)
        setMyTicketsPageNum(0)
      }
    } catch (err) {
      setCreateError(err instanceof Error ? err.message : 'Ошибка создания тикета')
    } finally {
      setCreateSending(false)
    }
  }

  const handleSendMessage = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!selectedTicketId || !newMessageContent.trim()) return
    setSendingMessage(true)
    try {
      await sendTicketMessage(selectedTicketId, newMessageContent.trim())
      setNewMessageContent('')
      const data = await getTicketMessages(selectedTicketId, 0, MESSAGES_PAGE_SIZE)
      setMessages(data)
    } catch {
      
    } finally {
      setSendingMessage(false)
    }
  }

  const handleCloseTicket = async (ticketId: string) => {
    try {
      await closeTicket(ticketId)
      setCloseSuccess(true)
      setSelectedTicketId(null)
      setView('list')
      if (isStudentTutor) {
        const data = await getMyTickets(myTicketsPageNum, PAGE_SIZE)
        setMyTicketsPage(data)
      }
      if (isAdmin) {
        getOpenTickets(openTicketsPageNum, PAGE_SIZE).then(setOpenTicketsPage)
        getMyInProgressTickets(inProgressPageNum, PAGE_SIZE).then(setInProgressPage)
        getAllTickets(allTicketsPageNum, PAGE_SIZE).then(setAllTicketsPage)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Ошибка закрытия')
    }
  }

  const statusLabel = (status: string) => {
    switch (status) {
      case 'OPEN': return 'Открыт'
      case 'IN_PROGRESS': return 'В работе'
      case 'CLOSED': return 'Закрыт'
      default: return status
    }
  }

  if (view === 'create' && isStudentTutor) {
    return (
      <div className="bg-white border border-gray-200 rounded-2xl p-6">
        <h2 className="text-xl font-semibold mb-4">Создать тикет</h2>
        {closeSuccess && <div className="mb-3 p-2 rounded bg-green-50 text-green-800 text-sm">Тикет закрыт.</div>}
        {createError && <div className="mb-3 p-2 rounded bg-red-50 text-red-800 text-sm">{createError}</div>}
        <form onSubmit={handleCreateTicket} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Тема</label>
            <input
              value={subject}
              onChange={(e) => setSubject(e.target.value)}
              className="w-full px-3 py-2 border border-gray-200 rounded-lg"
              placeholder="Тема"
              maxLength={255}
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Сообщение</label>
            <textarea
              value={message}
              onChange={(e) => setMessage(e.target.value)}
              className="w-full px-3 py-2 border border-gray-200 rounded-lg min-h-[120px]"
              placeholder="Сообщение"
              maxLength={4000}
            />
          </div>
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={createSending}
              className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50"
            >
              {createSending ? 'Отправка...' : 'Создать'}
            </button>
            <button
              type="button"
              onClick={() => { setView('list'); setCreateError(null) }}
              className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
            >
              Отмена
            </button>
          </div>
        </form>
      </div>
    )
  }

  if (view === 'thread' && selectedTicketId && messages) {
    return (
      <div className="bg-white border border-gray-200 rounded-2xl p-6">
        <div className="flex justify-between items-center mb-4">
          <button
            type="button"
            onClick={() => { setView('list'); setSelectedTicketId(null) }}
            className="text-blue-600 hover:underline"
          >
            ← К списку
          </button>
          <button
            type="button"
            onClick={() => handleCloseTicket(selectedTicketId)}
            className="px-3 py-1.5 rounded-lg border border-red-200 text-red-700 hover:bg-red-50 text-sm"
          >
            Закрыть тикет
          </button>
        </div>
        <div className="space-y-3 mb-6 max-h-[400px] overflow-y-auto">
          {messages.content.map((m: MessageDto) => (
            <div
              key={m.id}
              className={`p-3 rounded-lg ${m.author_role === 'SUPPORT' ? 'bg-blue-50' : 'bg-gray-50'}`}
            >
              <div className="text-xs text-gray-500 mb-1">
                {m.author_role === 'SUPPORT' ? 'Поддержка' : 'Вы'} · {formatDateTime(m.created_at)}
              </div>
              <div className="text-sm text-gray-800 whitespace-pre-wrap">{m.content}</div>
            </div>
          ))}
        </div>
        {messages.totalPages > 1 && (
          <Pagination
            currentPage={messagesPageNum}
            totalPages={messages.totalPages}
            onPageChange={setMessagesPageNum}
          />
        )}
        <form onSubmit={handleSendMessage} className="mt-4 flex gap-2">
          <textarea
            value={newMessageContent}
            onChange={(e) => setNewMessageContent(e.target.value)}
            className="flex-1 px-3 py-2 border border-gray-200 rounded-lg min-h-[80px]"
            placeholder="Введите сообщение..."
            maxLength={4000}
          />
          <button
            type="submit"
            disabled={sendingMessage || !newMessageContent.trim()}
            className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50 self-end"
          >
            Отправить
          </button>
        </form>
      </div>
    )
  }

  return (
    <div className="bg-white border border-gray-200 rounded-2xl p-6 space-y-6">
      <h2 className="text-xl font-semibold">Поддержка</h2>
      {error && <div className="p-2 rounded bg-red-50 text-red-800 text-sm">{error}</div>}
      {closeSuccess && <div className="p-2 rounded bg-green-50 text-green-800 text-sm">Тикет закрыт.</div>}

      {isStudentTutor && (
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => { setView('create'); setCreateError(null) }}
            className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700"
          >
            Создать тикет
          </button>
          <button
            type="button"
            onClick={() => { setView('list'); setMyTicketsPageNum(0) }}
            className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
          >
            Мои тикеты
          </button>
        </div>
      )}

      {isAdmin && (
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => { setView('list'); setAllTicketsPageNum(0) }}
            className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
          >
            Все тикеты
          </button>
          <button
            type="button"
            onClick={() => { setOpenTicketsPageNum(0); setView('open') }}
            className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
          >
            Открытые тикеты
          </button>
          <button
            type="button"
            onClick={() => { setInProgressPageNum(0); setView('inprogress') }}
            className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
          >
            В работе (мои)
          </button>
          <div className="flex gap-2 items-center">
            <input
              type="text"
              value={userIdSearch}
              onChange={(e) => setUserIdSearch(e.target.value)}
              placeholder="user_id"
              className="px-3 py-2 border border-gray-200 rounded-lg text-sm w-48"
            />
            <button
              type="button"
              onClick={() => { setSearchUserId(userIdSearch.trim()); setUserTicketsPageNum(0) }}
              className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50 text-sm"
            >
              Найти по user_id
            </button>
          </div>
        </div>
      )}

      {isStudentTutor && myTicketsPage && (
        <div>
          <h3 className="font-medium mb-2">Мои тикеты</h3>
          {loading ? (
            <p className="text-gray-500">Загрузка...</p>
          ) : !myTicketsPage.content?.length ? (
            <p className="text-gray-500 text-sm">Нет тикетов</p>
          ) : (
            <ul className="space-y-2">
              {myTicketsPage.content.map((t: TicketDto) => (
                <li key={t.id} className="border border-gray-200 rounded-lg p-3 flex justify-between items-center flex-wrap gap-2">
                  <div>
                    <span className="font-medium">{t.subject}</span>
                    <span className="ml-2 text-xs text-gray-500">{statusLabel(t.status)} · {formatDateTime(t.created_at)}</span>
                  </div>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() => { setSelectedTicketId(t.id); setView('thread'); setMessagesPageNum(0) }}
                      className="px-3 py-1 rounded border border-blue-200 text-blue-700 hover:bg-blue-50 text-sm"
                    >
                      Открыть
                    </button>
                    {t.status !== 'CLOSED' && (
                      <button
                        type="button"
                        onClick={() => handleCloseTicket(t.id)}
                        className="px-3 py-1 rounded border border-red-200 text-red-700 hover:bg-red-50 text-sm"
                      >
                        Закрыть
                      </button>
                    )}
                  </div>
                </li>
              ))}
            </ul>
          )}
          {myTicketsPage.totalPages > 1 && (
            <Pagination
              currentPage={myTicketsPageNum}
              totalPages={myTicketsPage.totalPages}
              onPageChange={setMyTicketsPageNum}
            />
          )}
        </div>
      )}

      {isAdmin && view === 'list' && allTicketsPage && (
        <div>
          <h3 className="font-medium mb-2">Все тикеты</h3>
          {loading ? (
            <p className="text-gray-500">Загрузка...</p>
          ) : !allTicketsPage.content?.length ? (
            <p className="text-gray-500 text-sm">Нет тикетов</p>
          ) : (
            <TicketList
              tickets={allTicketsPage.content}
              onOpen={(t) => { setSelectedTicketId(t.id); setView('thread'); setMessagesPageNum(0) }}
              onTake={async (ticketId) => {
                await takeTicket(ticketId)
                getOpenTickets(openTicketsPageNum, PAGE_SIZE).then(setOpenTicketsPage)
                getMyInProgressTickets(inProgressPageNum, PAGE_SIZE).then(setInProgressPage)
                getAllTickets(allTicketsPageNum, PAGE_SIZE).then(setAllTicketsPage)
              }}
              onClose={handleCloseTicket}
              statusLabel={statusLabel}
              showTake
            />
          )}
          {allTicketsPage.totalPages > 1 && (
            <Pagination
              currentPage={allTicketsPageNum}
              totalPages={allTicketsPage.totalPages}
              onPageChange={setAllTicketsPageNum}
            />
          )}
        </div>
      )}

      {isAdmin && view === 'open' && openTicketsPage && (
        <div>
          <h3 className="font-medium mb-2">Открытые тикеты</h3>
          {loading ? (
            <p className="text-gray-500">Загрузка...</p>
          ) : !openTicketsPage.content?.length ? (
            <p className="text-gray-500 text-sm">Нет открытых тикетов</p>
          ) : (
            <TicketList
              tickets={openTicketsPage.content}
              onOpen={(t) => { setSelectedTicketId(t.id); setView('thread'); setMessagesPageNum(0) }}
              onTake={async (ticketId) => {
                await takeTicket(ticketId)
                getOpenTickets(openTicketsPageNum, PAGE_SIZE).then(setOpenTicketsPage)
                getMyInProgressTickets(inProgressPageNum, PAGE_SIZE).then(setInProgressPage)
              }}
              onClose={handleCloseTicket}
              statusLabel={statusLabel}
              showTake
            />
          )}
          {openTicketsPage.totalPages > 1 && (
            <Pagination
              currentPage={openTicketsPageNum}
              totalPages={openTicketsPage.totalPages}
              onPageChange={setOpenTicketsPageNum}
            />
          )}
        </div>
      )}

      {isAdmin && view === 'inprogress' && inProgressPage && (
        <div>
          <h3 className="font-medium mb-2">В работе (мои)</h3>
          {loading ? (
            <p className="text-gray-500">Загрузка...</p>
          ) : !inProgressPage.content?.length ? (
            <p className="text-gray-500 text-sm">Нет тикетов в работе</p>
          ) : (
            <TicketList
              tickets={inProgressPage.content}
              onOpen={(t) => { setSelectedTicketId(t.id); setView('thread'); setMessagesPageNum(0) }}
              onTake={async () => {}}
              onClose={handleCloseTicket}
              statusLabel={statusLabel}
              showTake={false}
            />
          )}
          {inProgressPage.totalPages > 1 && (
            <Pagination
              currentPage={inProgressPageNum}
              totalPages={inProgressPage.totalPages}
              onPageChange={setInProgressPageNum}
            />
          )}
        </div>
      )}

      {isAdmin && searchUserId && userTicketsPage && (
        <div>
          <h3 className="font-medium mb-2">Тикеты пользователя {searchUserId}</h3>
          {loading ? (
            <p className="text-gray-500">Загрузка...</p>
          ) : !userTicketsPage.content?.length ? (
            <p className="text-gray-500 text-sm">Нет тикетов</p>
          ) : (
            <TicketList
              tickets={userTicketsPage.content}
              onOpen={(t) => { setSelectedTicketId(t.id); setView('thread'); setMessagesPageNum(0) }}
              onTake={async (ticketId) => {
                await takeTicket(ticketId)
                if (searchUserId) getTicketsByUserId(searchUserId, userTicketsPageNum, PAGE_SIZE).then(setUserTicketsPage)
              }}
              onClose={handleCloseTicket}
              statusLabel={statusLabel}
              showTake
            />
          )}
          {userTicketsPage.totalPages > 1 && (
            <Pagination
              currentPage={userTicketsPageNum}
              totalPages={userTicketsPage.totalPages}
              onPageChange={setUserTicketsPageNum}
            />
          )}
        </div>
      )}
    </div>
  )
}

function TicketList({
  tickets,
  onOpen,
  onTake,
  onClose,
  statusLabel,
  showTake,
}: {
  tickets: TicketDto[]
  onOpen: (t: TicketDto) => void
  onTake: (ticketId: string) => Promise<unknown>
  onClose: (ticketId: string) => void
  statusLabel: (s: string) => string
  showTake: boolean
}) {
  const [takingId, setTakingId] = useState<string | null>(null)
  return (
    <ul className="space-y-2">
      {tickets.map((t) => (
        <li key={t.id} className="border border-gray-200 rounded-lg p-3 flex justify-between items-center flex-wrap gap-2">
          <div>
            <span className="font-medium">{t.subject}</span>
            <span className="ml-2 text-xs text-gray-500">{statusLabel(t.status)} · {formatDateTime(t.created_at)}</span>
          </div>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => onOpen(t)}
              className="px-3 py-1 rounded border border-blue-200 text-blue-700 hover:bg-blue-50 text-sm"
            >
              Открыть
            </button>
            {showTake && t.status === 'OPEN' && (
              <button
                type="button"
                disabled={takingId === t.id}
                onClick={async () => {
                  setTakingId(t.id)
                  try {
                    await onTake(t.id)
                  } finally {
                    setTakingId(null)
                  }
                }}
                className="px-3 py-1 rounded border border-green-200 text-green-700 hover:bg-green-50 text-sm disabled:opacity-50"
              >
                Взять в работу
              </button>
            )}
            {t.status !== 'CLOSED' && (
              <button
                type="button"
                onClick={() => onClose(t.id)}
                className="px-3 py-1 rounded border border-red-200 text-red-700 hover:bg-red-50 text-sm"
              >
                Закрыть
              </button>
            )}
          </div>
        </li>
      ))}
    </ul>
  )
}
