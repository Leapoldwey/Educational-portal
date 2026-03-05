import { useAuth } from '@/modules/auth/api/useAuth'
import { useQuery } from '@tanstack/react-query'
import { Pagination } from '@/shared/components/Pagination'
import {
  cancelBooking,
  confirmBooking,
  createBooking,
  getCanceledStudentBookings,
  getCanceledTutorBookings,
  getCompletedStudentBookings,
  getCompletedTutorBookings,
  getConfirmedStudentBookings,
  getConfirmedTutorBookings,
  getTutorBookings,
  rejectBooking,
  updateBooking,
  type BookingDto,
  type PageBookingDto,
} from '@/modules/schedule/api/scheduleApi'
import { getActorType } from '@/shared/utils/actorType'
import { getMyProfile as getMyStudentProfile, getStudentSlimById, getStudentAvatarUrl, searchStudentsByName } from '@/modules/student/api/studentApi'
import { getMyTutorProfile, getTutorById, getTutorAvatarUrl, type TutorProfileDto } from '@/modules/tutor/api/tutorApi'
import { formatDateTime } from '@/shared/utils/formatters'
import { parseDateTimeToLocal, dateTimeLocalToBackend } from '@/shared/utils/dateParsing'
import { useEffect, useMemo, useState } from 'react'
import { createReview, getStudentReviews, updateReview, type PageReviewDto } from '@/modules/review/api/reviewApi'

export function BookingsPage() {
  const { user } = useAuth()
  const actorType = getActorType() ?? (user?.roles?.includes('ROLE_TUTOR') ? 'TUTOR' : 'STUDENT')
  const [tab, setTab] = useState<'upcoming' | 'completed' | 'canceled' | 'pending'>('upcoming')
  const [upcomingPage, setUpcomingPage] = useState(0)
  const [completedPage, setCompletedPage] = useState(0)
  const [canceledPage, setCanceledPage] = useState(0)
  const [pendingPage, setPendingPage] = useState(0)
  const pageSize = 5
  const [busyBookingId, setBusyBookingId] = useState<string | null>(null)
  const [participantByBookingId, setParticipantByBookingId] = useState<Record<string, { id: string; name: string; avatar?: string }>>({})
  const [isReviewModalOpen, setIsReviewModalOpen] = useState(false)
  const [reviewBooking, setReviewBooking] = useState<BookingDto | null>(null)
  const [editingReviewId, setEditingReviewId] = useState<string | null>(null)
  const [reviewRating, setReviewRating] = useState(5)
  const [reviewText, setReviewText] = useState('')
  const [reviewError, setReviewError] = useState<string | null>(null)
  const [tutorNameByReviewId, setTutorNameByReviewId] = useState<Record<string, string>>({})
  const [loadingTutorForReviewId, setLoadingTutorForReviewId] = useState<string | null>(null)
  const [editingBooking, setEditingBooking] = useState<BookingDto | null>(null)
  const [editBookingForm, setEditBookingForm] = useState({ start_time: '', end_time: '' })
  const [editBookingSaving, setEditBookingSaving] = useState(false)
  const [editBookingError, setEditBookingError] = useState<string | null>(null)
  const [isCreateBookingOpen, setIsCreateBookingOpen] = useState(false)
  const [createStudentQuery, setCreateStudentQuery] = useState('')
  const [createStudentResults, setCreateStudentResults] = useState<Array<{ student_id: string; display_name?: string }>>([])
  const [createStudentSearching, setCreateStudentSearching] = useState(false)
  const [selectedCreateStudent, setSelectedCreateStudent] = useState<{ student_id: string; display_name?: string } | null>(null)
  const [createBookingForm, setCreateBookingForm] = useState({ start_time: '', end_time: '' })
  const [createBookingSaving, setCreateBookingSaving] = useState(false)
  const [createBookingError, setCreateBookingError] = useState<string | null>(null)
  const statusLabel = (status: BookingDto['status']) => {
    switch (status) {
      case 'PENDING':
        return 'Ожидает подтверждения'
      case 'CONFIRMED':
        return 'Подтверждено'
      case 'REJECTED':
        return 'Отклонено'
      case 'CANCELLED':
        return 'Отменено'
      default:
        return status
    }
  }

  const { data: profileId } = useQuery({
    queryKey: ['schedule-profile-id', actorType, user?.id],
    queryFn: async () => {
      if (!user?.id) return null
      if (actorType === 'TUTOR') {
        const tutor = await getMyTutorProfile()
        return tutor.id
      }
      const student = await getMyStudentProfile()
      return student.id
    },
    enabled: !!user?.id,
  })

  const { data: upcomingBookings, isLoading, isError, refetch } = useQuery<PageBookingDto>({
    queryKey: ['bookings-upcoming', actorType, profileId, upcomingPage, pageSize],
    queryFn: async () => {
      if (!profileId) return { content: [], totalPages: 0, totalElements: 0, size: pageSize, number: upcomingPage, first: true, last: true, empty: true }
      return actorType === 'TUTOR'
        ? getConfirmedTutorBookings(profileId, upcomingPage, pageSize)
        : getConfirmedStudentBookings(profileId, upcomingPage, pageSize)
    },
    enabled: !!profileId,
  })
  const { data: completedBookings } = useQuery<PageBookingDto>({
    queryKey: ['bookings-completed', actorType, profileId, completedPage, pageSize],
    queryFn: async () => {
      if (!profileId) return { content: [], totalPages: 0, totalElements: 0, size: pageSize, number: completedPage, first: true, last: true, empty: true }
      return actorType === 'TUTOR'
        ? getCompletedTutorBookings(profileId, completedPage, pageSize)
        : getCompletedStudentBookings(profileId, completedPage, pageSize)
    },
    enabled: !!profileId,
  })
  const { data: canceledBookings } = useQuery<PageBookingDto>({
    queryKey: ['bookings-canceled', actorType, profileId, canceledPage, pageSize],
    queryFn: async () => {
      if (!profileId) return { content: [], totalPages: 0, totalElements: 0, size: pageSize, number: canceledPage, first: true, last: true, empty: true }
      return actorType === 'TUTOR'
        ? getCanceledTutorBookings(profileId, canceledPage, pageSize)
        : getCanceledStudentBookings(profileId, canceledPage, pageSize)
    },
    enabled: !!profileId,
  })
  const { data: pendingBookings } = useQuery<PageBookingDto>({
    queryKey: ['bookings-pending', actorType, profileId, pendingPage, pageSize],
    queryFn: async () => {
      if (!profileId) return { content: [], totalPages: 0, totalElements: 0, size: pageSize, number: pendingPage, first: true, last: true, empty: true }
      if (actorType === 'TUTOR') {
        const allBookings = await getTutorBookings(profileId, 0, 200)
        const pendingOnly = (allBookings.content || []).filter((item) => item.status === 'PENDING')
        const startIndex = pendingPage * pageSize
        const endIndex = startIndex + pageSize
        const paginatedContent = pendingOnly.slice(startIndex, endIndex)
        const totalPages = Math.ceil(pendingOnly.length / pageSize)
        return { content: paginatedContent, totalPages, totalElements: pendingOnly.length, size: pageSize, number: pendingPage, first: pendingPage === 0, last: pendingPage >= totalPages - 1, empty: paginatedContent.length === 0 }
      }
      return { content: [], totalPages: 0, totalElements: 0, size: pageSize, number: pendingPage, first: true, last: true, empty: true }
    },
    enabled: !!profileId,
  })

  const { data: myReviewsPage, refetch: refetchMyReviews } = useQuery<PageReviewDto>({
    queryKey: ['my-reviews', actorType, profileId],
    queryFn: async () => {
      if (!profileId || actorType !== 'STUDENT') return { totalElements: 0, totalPages: 0, size: 20, content: [], number: 0, first: true, last: true, empty: true }
      return getStudentReviews(profileId, 0, 50)
    },
    enabled: actorType === 'STUDENT' && !!profileId,
  })

  const list = useMemo(() => {
    if (tab === 'upcoming') return upcomingBookings?.content ?? []
    if (tab === 'completed') return completedBookings?.content ?? []
    if (tab === 'canceled') return canceledBookings?.content ?? []
    return pendingBookings?.content ?? []
  }, [canceledBookings?.content, completedBookings?.content, pendingBookings?.content, tab, upcomingBookings?.content])

  const currentTotalPages =
    tab === 'upcoming'
      ? upcomingBookings?.totalPages || 0
      : tab === 'completed'
        ? completedBookings?.totalPages || 0
        : tab === 'canceled'
          ? canceledBookings?.totalPages || 0
          : pendingBookings?.totalPages || 0
  const currentPage =
    tab === 'upcoming'
      ? upcomingPage
      : tab === 'completed'
        ? completedPage
        : tab === 'canceled'
          ? canceledPage
          : pendingPage
  const setCurrentPage = (page: number) => {
    if (tab === 'upcoming') setUpcomingPage(page)
    else if (tab === 'completed') setCompletedPage(page)
    else if (tab === 'canceled') setCanceledPage(page)
    else setPendingPage(page)
  }

  const myReviewsByBookingId = useMemo(() => {
    const map = new Map<string, { id: string; rating: number; text: string }>()
    const reviews = myReviewsPage?.content || []
    reviews.forEach((review) => {
      if (review.bookingId) {
        map.set(review.bookingId, { id: review.id, rating: review.rating, text: review.text })
      }
    })
    return map
  }, [myReviewsPage])

  useEffect(() => {
    if (list.length === 0) return
    void (async () => {
      const entries = await Promise.all(
        list.map(async (booking) => {
          try {
            if (actorType === 'TUTOR') {
              const student = await getStudentSlimById(booking.student_id)
              let avatarUrl: string | null = null
              try {
                avatarUrl = await getStudentAvatarUrl(student.student_id)
              } catch {
                avatarUrl = null
              }
              return [booking.id, { id: student.student_id, name: student.display_name || student.student_id, avatar: avatarUrl ?? undefined }] as const
            }
            const tutor = await getTutorById(booking.tutor_id)
            let avatarUrl: string | null = null
            try {
              avatarUrl = await getTutorAvatarUrl(tutor.id)
            } catch {
              avatarUrl = null
            }
            return [booking.id, { id: tutor.id || booking.tutor_id, name: tutor.display_name || tutor.displayName || booking.tutor_id, avatar: avatarUrl ?? undefined }] as const
          } catch {
            const fallbackId = actorType === 'TUTOR' ? booking.student_id : booking.tutor_id
            return [booking.id, { id: fallbackId, name: fallbackId, avatar: undefined }] as const
          }
        }),
      )
      const next = Object.fromEntries(entries) as Record<string, { id: string; name: string; avatar?: string }>
      setParticipantByBookingId((prev) => ({ ...prev, ...next }))
    })()
  }, [actorType, list])

  if (isLoading) {
    return (
      <div className="py-8">
        <h1 className="text-2xl font-bold text-gray-900 mb-6">Мои бронирования</h1>
        <div className="text-gray-500">Загрузка...</div>
      </div>
    )
  }

  if (isError) {
    return (
      <div className="py-8">
        <h1 className="text-2xl font-bold text-gray-900 mb-6">Мои бронирования</h1>
        <div className="text-red-600">
          Не удалось загрузить бронирования. Убедитесь, что Schedule Service (8083) запущен.
        </div>
      </div>
    )
  }

  return (
    <div className="py-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-4">Мое расписание</h1>
      {actorType === 'TUTOR' && (
        <div className="mb-4">
          <button
            type="button"
            onClick={() => {
              setIsCreateBookingOpen(true)
              setSelectedCreateStudent(null)
              setCreateStudentQuery('')
              setCreateStudentResults([])
              setCreateBookingForm({ start_time: '', end_time: '' })
              setCreateBookingError(null)
            }}
            className="px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700"
          >
            Создать встречу
          </button>
        </div>
      )}
      <div className="mb-6 flex flex-wrap gap-2">
        {[
          { id: 'upcoming', label: 'Предстоящие' },
          { id: 'pending', label: 'Ожидают подтверждения' },
          { id: 'completed', label: 'Прошедшие' },
          { id: 'canceled', label: 'Отмененные' },
        ]
          .filter((item) => actorType === 'TUTOR' || item.id !== 'pending')
          .map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setTab(item.id as 'upcoming' | 'pending' | 'completed' | 'canceled')}
              className={`px-3 py-1.5 rounded-lg text-sm border ${
                tab === item.id ? 'bg-blue-600 border-blue-600 text-white' : 'border-gray-200 hover:bg-gray-50'
              }`}
            >
              {item.label}
            </button>
          ))}
      </div>
      {list.length === 0 ? (
        <p className="text-gray-600">В этом разделе пока нет встреч.</p>
      ) : (
        <ul className="space-y-4">
          {list.map((b) => (
            <li
              key={b.id}
              className="bg-white border border-gray-200 rounded-lg p-4 flex justify-between items-start"
            >
              <div>
                {participantByBookingId[b.id] && (
                  <div className="mb-2 flex items-center gap-2">
                    {participantByBookingId[b.id].avatar ? (
                      <img src={participantByBookingId[b.id].avatar} alt="" className="h-8 w-8 rounded-full object-cover" />
                    ) : (
                      <div className="h-8 w-8 rounded-full bg-gray-100 flex items-center justify-center text-gray-500 text-xs">
                        {(participantByBookingId[b.id].name || 'U').charAt(0).toUpperCase()}
                      </div>
                    )}
                    <div className="text-xs text-gray-600">
                      <div className="font-medium text-gray-800">{participantByBookingId[b.id].name}</div>
                      <div>ID: {participantByBookingId[b.id].id}</div>
                    </div>
                  </div>
                )}
                <p className="text-gray-900 font-medium">
                  Начало встречи: {formatDateTime(b.start_time)}
                </p>
                <p className="text-gray-900 font-medium">
                  Конец встречи: {formatDateTime(b.end_time)}
                </p>
                <p className="text-sm text-gray-500">
                  Статус: {statusLabel(b.status)}
                </p>
                {tab === 'upcoming' && b.meeting_url && (
                  <p className="text-sm mt-2">
                    <a href={b.meeting_url} target="_blank" rel="noopener noreferrer" className="text-blue-600 hover:underline">
                      Ссылка на конференцию
                    </a>
                  </p>
                )}
              </div>
              <div className="flex flex-wrap gap-2">
                {actorType === 'TUTOR' && tab === 'upcoming' && b.status === 'CONFIRMED' && (
                  <button
                    type="button"
                    onClick={() => {
                      setEditingBooking(b)
                      setEditBookingForm({
                        start_time: parseDateTimeToLocal(b.start_time),
                        end_time: parseDateTimeToLocal(b.end_time),
                      })
                      setEditBookingError(null)
                    }}
                    className="px-3 py-1.5 rounded-lg border border-gray-200 text-xs hover:bg-gray-50"
                  >
                    Редактировать
                  </button>
                )}
                {actorType === 'TUTOR' && tab === 'pending' && b.status === 'PENDING' && (
                  <>
                    <button
                      onClick={async () => {
                        try {
                          setBusyBookingId(b.id)
                          await confirmBooking(b.id)
                          await refetch()
                        } finally {
                          setBusyBookingId(null)
                        }
                      }}
                      disabled={busyBookingId === b.id}
                      className="px-3 py-1.5 rounded-lg bg-green-600 text-white text-xs hover:bg-green-700 disabled:opacity-50"
                    >
                      Подтвердить
                    </button>
                    <button
                      onClick={async () => {
                        try {
                          setBusyBookingId(b.id)
                          await rejectBooking(b.id)
                          await refetch()
                        } finally {
                          setBusyBookingId(null)
                        }
                      }}
                      disabled={busyBookingId === b.id}
                      className="px-3 py-1.5 rounded-lg bg-red-600 text-white text-xs hover:bg-red-700 disabled:opacity-50"
                    >
                      Отклонить
                    </button>
                  </>
                )}
                {(tab === 'upcoming' || tab === 'pending') && (b.status === 'PENDING' || b.status === 'CONFIRMED') && !(actorType === 'TUTOR' && tab === 'pending') && (
                  <button
                    onClick={async () => {
                      try {
                        setBusyBookingId(b.id)
                        await cancelBooking(b.id, actorType)
                        await refetch()
                      } finally {
                        setBusyBookingId(null)
                      }
                    }}
                    disabled={busyBookingId === b.id}
                    className="px-3 py-1.5 rounded-lg border border-gray-200 text-xs hover:bg-gray-50 disabled:opacity-50"
                  >
                    Отменить
                  </button>
                )}
                {actorType === 'STUDENT' && tab === 'completed' && (
                  <button
                    type="button"
                    onClick={() => {
                      const existing = myReviewsByBookingId.get(b.id)
                      setReviewBooking(b)
                      setEditingReviewId(existing?.id ?? null)
                      setReviewRating(existing?.rating ?? 5)
                      setReviewText(existing?.text ?? '')
                      setReviewError(null)
                      setIsReviewModalOpen(true)
                    }}
                    className="px-3 py-1.5 rounded-lg border border-blue-200 text-blue-700 text-xs hover:bg-blue-50"
                  >
                    Оставить отзыв
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
      {currentTotalPages > 1 && (
        <div className="mt-4">
          <Pagination currentPage={currentPage} totalPages={currentTotalPages} onPageChange={setCurrentPage} />
        </div>
      )}
      {actorType === 'STUDENT' && (
        <div className="mt-8 border-t border-gray-200 pt-6">
          <h2 className="text-xl font-semibold text-gray-900 mb-3">Мои отзывы</h2>
          {(!myReviewsPage || myReviewsPage.content.length === 0) ? (
            <p className="text-gray-500 text-sm">Вы еще не оставляли отзывы.</p>
          ) : (
            <div className="space-y-3">
              {myReviewsPage.content.map((review) => (
                <div key={review.id} className="bg-white border border-gray-200 rounded-lg p-3">
                  <div className="flex items-center justify-between flex-wrap gap-2">
                    <div className="text-amber-500">
                      {Array.from({ length: 5 }).map((_, i) => (
                        <span key={i} className={i < review.rating ? 'opacity-100' : 'opacity-25'}>★</span>
                      ))}
                    </div>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={async () => {
                          if (tutorNameByReviewId[review.id]) return
                          setLoadingTutorForReviewId(review.id)
                          try {
                            const tutor = await getTutorById(review.tutorId) as TutorProfileDto
                            const name = tutor?.display_name ?? tutor?.display_name ?? review.tutorId
                            setTutorNameByReviewId((prev) => ({ ...prev, [review.id]: name }))
                          } catch {
                            setTutorNameByReviewId((prev) => ({ ...prev, [review.id]: review.tutorId }))
                          } finally {
                            setLoadingTutorForReviewId(null)
                          }
                        }}
                        disabled={loadingTutorForReviewId === review.id}
                        className="text-xs px-2 py-1 rounded border border-blue-200 text-blue-700 hover:bg-blue-50 disabled:opacity-50"
                      >
                        {loadingTutorForReviewId === review.id ? '…' : tutorNameByReviewId[review.id] ? `Преподаватель: ${tutorNameByReviewId[review.id]}` : 'Подробнее'}
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setReviewBooking({
                            id: review.bookingId || '',
                            tutor_id: review.tutorId,
                            student_id: review.studentId,
                            start_time: '',
                            end_time: '',
                            status: 'CONFIRMED',
                          })
                          setEditingReviewId(review.id)
                          setReviewRating(review.rating)
                          setReviewText(review.text || '')
                          setReviewError(null)
                          setIsReviewModalOpen(true)
                        }}
                        className="text-xs px-2 py-1 rounded border border-gray-200 hover:bg-gray-50"
                      >
                        Редактировать
                      </button>
                    </div>
                  </div>
                  <div className="text-sm text-gray-700 mt-2">{review.text || 'Без текста'}</div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}
      {isReviewModalOpen && reviewBooking && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
          <div className="w-full max-w-md bg-white rounded-xl border border-gray-200 p-4">
            <h3 className="font-semibold text-gray-900 mb-3">Отзыв о встрече</h3>
            <div className="mb-3">
              <label className="text-sm text-gray-600">Оценка</label>
              <div className="mt-1 flex gap-1 text-xl text-amber-500">
                {Array.from({ length: 5 }).map((_, i) => (
                  <button key={i} type="button" onClick={() => setReviewRating(i + 1)} className={i < reviewRating ? 'opacity-100' : 'opacity-25'}>
                    ★
                  </button>
                ))}
              </div>
            </div>
            <textarea
              value={reviewText}
              onChange={(e) => setReviewText(e.target.value)}
              className="w-full border border-gray-200 rounded-lg px-3 py-2 min-h-[100px]"
              placeholder="Текст отзыва"
            />
            {reviewError && <div className="mt-2 text-xs text-red-600">{reviewError}</div>}
            <div className="mt-3 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => {
                  setIsReviewModalOpen(false)
                  setEditingReviewId(null)
                }}
                className="px-3 py-2 border border-gray-200 rounded-lg"
              >
                Отмена
              </button>
              <button
                type="button"
                onClick={async () => {
                  try {
                    if (!reviewBooking.id && !editingReviewId) {
                      setReviewError('Не удалось определить встречу для отзыва')
                      return
                    }
                    if (editingReviewId) {
                      await updateReview(editingReviewId, { rating: reviewRating, text: reviewText })
                    } else {
                      await createReview({
                        tutor_id: reviewBooking.tutor_id,
                        booking_id: reviewBooking.id,
                        rating: reviewRating,
                        text: reviewText,
                        visible: true,
                      })
                    }
                    await refetchMyReviews()
                    setIsReviewModalOpen(false)
                    setEditingReviewId(null)
                  } catch (err) {
                    setReviewError(err instanceof Error ? err.message : 'Не удалось сохранить отзыв')
                  }
                }}
                className="px-3 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700"
              >
                Сохранить
              </button>
            </div>
          </div>
        </div>
      )}

      {editingBooking && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
          <div className="w-full max-w-md bg-white rounded-xl border border-gray-200 p-4">
            <h3 className="font-semibold text-gray-900 mb-3">Редактировать встречу</h3>
            {editBookingError && <div className="mb-2 text-sm text-red-600">{editBookingError}</div>}
            <div className="space-y-3">
              <div>
                <label className="block text-sm text-gray-600 mb-1">Начало</label>
                <input
                  type="datetime-local"
                  value={editBookingForm.start_time}
                  onChange={(e) => setEditBookingForm((f) => ({ ...f, start_time: e.target.value }))}
                  className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                />
              </div>
              <div>
                <label className="block text-sm text-gray-600 mb-1">Конец</label>
                <input
                  type="datetime-local"
                  value={editBookingForm.end_time}
                  onChange={(e) => setEditBookingForm((f) => ({ ...f, end_time: e.target.value }))}
                  className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                />
              </div>
            </div>
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setEditingBooking(null)}
                className="px-3 py-2 border border-gray-200 rounded-lg"
              >
                Отмена
              </button>
              <button
                type="button"
                disabled={editBookingSaving}
                onClick={async () => {
                  if (!editingBooking?.id) return
                  const start = dateTimeLocalToBackend(editBookingForm.start_time)
                  const end = dateTimeLocalToBackend(editBookingForm.end_time)
                  if (!start || !end) {
                    setEditBookingError('Укажите начало и конец')
                    return
                  }
                  setEditBookingSaving(true)
                  setEditBookingError(null)
                  try {
                    await updateBooking(editingBooking.id, { start_time: start, end_time: end }, 'TUTOR')
                    setEditingBooking(null)
                    await refetch()
                  } catch (err) {
                    setEditBookingError(err instanceof Error ? err.message : 'Ошибка сохранения')
                  } finally {
                    setEditBookingSaving(false)
                  }
                }}
                className="px-3 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50"
              >
                {editBookingSaving ? 'Сохранение...' : 'Сохранить'}
              </button>
            </div>
          </div>
        </div>
      )}

      {isCreateBookingOpen && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
          <div className="w-full max-w-md bg-white rounded-xl border border-gray-200 p-4 max-h-[90vh] overflow-y-auto">
            <h3 className="font-semibold text-gray-900 mb-3">Создать встречу</h3>
            {createBookingError && <div className="mb-2 text-sm text-red-600">{createBookingError}</div>}
            <div className="space-y-3">
              <div>
                <label className="block text-sm text-gray-600 mb-1">Поиск студента по имени</label>
                <input
                  type="text"
                  value={createStudentQuery}
                  onChange={(e) => {
                    setCreateStudentQuery(e.target.value)
                    setSelectedCreateStudent(null)
                  }}
                  onBlur={() => {
                    if (!createStudentQuery.trim()) setCreateStudentResults([])
                  }}
                  placeholder="Введите имя"
                  className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                />
                <button
                  type="button"
                  onClick={async () => {
                    if (!createStudentQuery.trim()) return
                    setCreateStudentSearching(true)
                    try {
                      const data = await searchStudentsByName(createStudentQuery.trim(), 0, 10)
                      setCreateStudentResults(data.content || [])
                    } catch {
                      setCreateStudentResults([])
                    } finally {
                      setCreateStudentSearching(false)
                    }
                  }}
                  disabled={createStudentSearching}
                  className="mt-2 px-3 py-1.5 text-sm rounded-lg border border-gray-200 hover:bg-gray-50 disabled:opacity-50"
                >
                  Найти
                </button>
                {createStudentResults.length > 0 && (
                  <ul className="mt-2 border border-gray-200 rounded-lg divide-y max-h-32 overflow-y-auto">
                    {createStudentResults.map((s) => (
                      <li key={s.student_id}>
                        <button
                          type="button"
                          onClick={() => {
                            setSelectedCreateStudent(s)
                            setCreateStudentResults([])
                            setCreateStudentQuery(s.display_name || s.student_id)
                          }}
                          className="w-full text-left px-3 py-2 hover:bg-gray-50 text-sm"
                        >
                          {s.display_name || s.student_id}
                        </button>
                      </li>
                    ))}
                  </ul>
                )}
                {selectedCreateStudent && (
                  <p className="mt-2 text-sm text-gray-600">Студент: {selectedCreateStudent.display_name || selectedCreateStudent.student_id}</p>
                )}
              </div>
              <div>
                <label className="block text-sm text-gray-600 mb-1">Начало</label>
                <input
                  type="datetime-local"
                  value={createBookingForm.start_time}
                  onChange={(e) => setCreateBookingForm((f) => ({ ...f, start_time: e.target.value }))}
                  className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                />
              </div>
              <div>
                <label className="block text-sm text-gray-600 mb-1">Конец</label>
                <input
                  type="datetime-local"
                  value={createBookingForm.end_time}
                  onChange={(e) => setCreateBookingForm((f) => ({ ...f, end_time: e.target.value }))}
                  className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                />
              </div>
            </div>
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setIsCreateBookingOpen(false)}
                className="px-3 py-2 border border-gray-200 rounded-lg"
              >
                Отмена
              </button>
              <button
                type="button"
                disabled={createBookingSaving || !selectedCreateStudent}
                onClick={async () => {
                  if (!selectedCreateStudent) return
                  const start = dateTimeLocalToBackend(createBookingForm.start_time)
                  const end = dateTimeLocalToBackend(createBookingForm.end_time)
                  if (!start || !end) {
                    setCreateBookingError('Укажите начало и конец')
                    return
                  }
                  setCreateBookingSaving(true)
                  setCreateBookingError(null)
                  try {
                    await createBooking(
                      { counterparty_id: selectedCreateStudent.student_id, start_time: start, end_time: end },
                      'TUTOR',
                    )
                    setIsCreateBookingOpen(false)
                    await refetch()
                  } catch (err) {
                    setCreateBookingError(err instanceof Error ? err.message : 'Ошибка создания')
                  } finally {
                    setCreateBookingSaving(false)
                  }
                }}
                className="px-3 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50"
              >
                {createBookingSaving ? 'Создание...' : 'Создать'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
