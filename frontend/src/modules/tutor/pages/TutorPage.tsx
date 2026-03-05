import { useNavigate, useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { getTutorById, getTutorSubjectsPage, getSubjectsPage, getMyTutorProfile, getTutorAvatarUrl, downloadCredential } from '@/modules/tutor/api/tutorApi'
import type { TutorExperienceDto } from '@/modules/tutor/types/types'
import { getTutorRating, getTutorReviews, reportReview, type ReviewDto, type PageReviewDto } from '@/modules/review/api/reviewApi'
import { useState, useEffect } from 'react'
import { Pagination } from '@/shared/components/Pagination'
import { usePreservedBack } from '@/shared/hooks/usePreservedBack'
import { formatDateOnly, formatDateTime } from '@/shared/utils/formatters'
import { formatGrade, formatStage } from '@/shared/utils/tutorLabels'
import { createConversation } from '@/modules/chat/api/chatApi'
import { useAuth } from '@/modules/auth/api/useAuth'
import { getActorType } from '@/shared/utils/actorType'
import { getMyProfile as getMyStudentProfile } from '@/modules/student/api/studentApi'

export function TutorPage() {
  const navigate = useNavigate()
  const { user } = useAuth()
  const { id } = useParams<{ id: string }>()
  const goBack = usePreservedBack('/tutors', 'tutors:return')
  const [reviewsPage, setReviewsPage] = useState(0)
  const [reviewsSize] = useState(5)
  const [isCreatingConversation, setIsCreatingConversation] = useState(false)
  const [chatStartError, setChatStartError] = useState<string | null>(null)
  const [tutorAvatarUrl, setTutorAvatarUrl] = useState<string | null>(null)
  const [reportReviewId, setReportReviewId] = useState<string | null>(null)
  const [reportingReviewId, setReportingReviewId] = useState<string | null>(null)

  const { data: tutor, isLoading, isError } = useQuery({
    queryKey: ['tutor', id],
    queryFn: () => getTutorById(id!),
    enabled: !!id,
  })

  const { data: rating } = useQuery({
    queryKey: ['tutor-rating', id],
    queryFn: () => getTutorRating(id!),
    enabled: !!id,
  })

  const { data: reviewsData } = useQuery({
    queryKey: ['tutor-reviews', id, reviewsPage, reviewsSize],
    queryFn: async () => {
      try {
        
        return await getTutorReviews(id!, reviewsPage, reviewsSize)
      } catch {
        return { 
          content: [], 
          totalElements: 0, 
          totalPages: 0,
          number: reviewsPage,
          size: reviewsSize,
          first: true,
          last: true,
          empty: true
        } as PageReviewDto
      }
    },
    enabled: !!id,
  })
  const { data: subjectNamesMap } = useQuery({
    queryKey: ['subject-map'],
    queryFn: async () => {
      const allSubjects = await getSubjectsPage({ page: 0, size: 200 })
      return new Map((allSubjects.content || []).map((subject) => [subject.id, subject.name]))
    },
  })
  const { data: tutorSubjectsPage } = useQuery({
    queryKey: ['tutor-subjects', id],
    queryFn: async () => {
      const page = await getTutorSubjectsPage({ page: 0, size: 200 })
      return (page.content || []).filter((item) => item.tutor_id === id)
    },
    enabled: !!id,
  })

  useEffect(() => {
    if (!id || !tutor?.id) return
    getTutorAvatarUrl(tutor.id)
      .then((url) => setTutorAvatarUrl(url))
      .catch(() => setTutorAvatarUrl(null))
  }, [id, tutor?.id])

  const reviews = reviewsData?.content ?? ([] as ReviewDto[])

  const ReviewsSection = () => {
    if (!reviewsData || reviewsData.empty) {
      return (
        <div className="mt-6">
          <h2 className="font-semibold text-gray-900 mb-2">Отзывы</h2>
          <p className="text-gray-500">Пока нет отзывов</p>
        </div>
      )
    }

    return (
      <div className="mt-8">
        <div className="flex justify-between items-center mb-4">
          <h2 className="font-semibold text-gray-900">Отзывы</h2>
          <span className="text-sm text-gray-500">
            {reviewsData.totalElements} отзывов
          </span>
        </div>

        <ul className="space-y-3">
          {reviews.map((r) => (
            <li key={r.id} className="border border-gray-200 rounded-xl p-4 bg-white">
              <div className="flex items-center justify-between gap-3 flex-wrap">
                <div>
                  <div className="text-sm font-medium text-gray-800">{r.studentName || r.username || 'Студент'}</div>
                  <div className="flex items-center gap-1 text-amber-500">
                    {Array.from({ length: 5 }).map((_, index) => (
                      <span key={index} className={index < r.rating ? 'opacity-100' : 'opacity-25'}>
                        ★
                      </span>
                    ))}
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <span className="text-xs text-gray-500">
                    {formatDateTime(r.createdAt)}
                  </span>
                  <button
                    type="button"
                    onClick={() => setReportReviewId(r.id)}
                    className="text-xs px-2 py-1 rounded border border-red-200 text-red-700 hover:bg-red-50"
                  >
                    Пожаловаться
                  </button>
                </div>
              </div>
              <p className="text-gray-700 mt-2">{r.text || 'Без текста'}</p>
            </li>
          ))}
        </ul>
        {reportReviewId && (
          <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
            <div className="bg-white rounded-xl p-6 max-w-sm w-full shadow-xl">
              <h3 className="font-semibold text-gray-900 mb-2">Пожаловаться на отзыв</h3>
              <p className="text-sm text-gray-600 mb-4">Отправить жалобу на этот отзыв модераторам?</p>
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setReportReviewId(null)}
                  className="px-3 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
                >
                  Отмена
                </button>
                <button
                  type="button"
                  disabled={reportingReviewId === reportReviewId}
                  onClick={async () => {
                    if (!reportReviewId) return
                    setReportingReviewId(reportReviewId)
                    try {
                      await reportReview(reportReviewId)
                      setReportReviewId(null)
                    } catch {
                      
                    } finally {
                      setReportingReviewId(null)
                    }
                  }}
                  className="px-3 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50"
                >
                  Пожаловаться
                </button>
              </div>
            </div>
          </div>
        )}

        {reviewsData.totalPages > 1 && (
          <div className="mt-4">
            <Pagination
              currentPage={reviewsPage}
              totalPages={reviewsData.totalPages}
              onPageChange={setReviewsPage}
            />
          </div>
        )}
      </div>
    )
  }

  if (!id) {
    return (
      <div className="py-8">
        <button onClick={goBack} className="text-indigo-600 hover:underline">Назад к каталогу</button>
        <p className="mt-4 text-gray-600">Не указан ID репетитора.</p>
      </div>
    )
  }

  if (isLoading) {
    return (
      <div className="py-8">
        <button onClick={goBack} className="text-indigo-600 hover:underline">Назад к каталогу</button>
        <div className="mt-6 text-gray-500">Загрузка...</div>
      </div>
    )
  }

  if (isError || !tutor) {
    return (
      <div className="py-8">
        <button onClick={goBack} className="text-indigo-600 hover:underline">Назад к каталогу</button>
        <p className="mt-4 text-red-600">Не удалось загрузить профиль репетитора.</p>
      </div>
    )
  }

  const ratingReviewsCount =
    rating?.reviewsCount != null && rating.reviewsCount > 0
      ? <span className="text-gray-500"> ({rating.reviewsCount} отзывов)</span>
      : null

  const ratingBlock =
    rating?.avgRating != null || tutor.rating != null ? (
      <p className="text-gray-600 mt-1">
        Рейтинг: {(rating?.avgRating ?? tutor.rating ?? 0).toFixed(1)}
        {ratingReviewsCount}
      </p>
    ) : null

  const tutorViewCount = tutor.views ?? tutor.view_count ?? tutor.views_count
  const tutorExperienceYears = tutor.experience_years ?? tutor.experienceYears
  const tutorDisplayName = tutor.display_name || tutor.displayName || tutor.headline || 'Преподаватель'
  const tutorAvatar = tutorAvatarUrl || tutor.avatar_url || tutor.avatarUrl
  const tutorHourlyRate = tutor.hourly_rate ?? tutor.hourlyRate
  const tutorGrades = Array.isArray(tutor.grade) ? tutor.grade : tutor.grade ? [tutor.grade] : []
  const tutorStages = Array.isArray(tutor.stage) ? tutor.stage : tutor.stage ? [tutor.stage] : []
  const currentUserDisplayName =
    (user as { display_name?: string; displayName?: string; name?: string } | null)?.display_name ||
    (user as { display_name?: string; displayName?: string; name?: string } | null)?.displayName ||
    (user as { display_name?: string; displayName?: string; name?: string } | null)?.name ||
    user?.email?.split('@')[0] ||
    'Пользователь'

  const resolveCurrentUserDisplayName = async () => {
    const actorType = getActorType()
    try {
      if (actorType === 'TUTOR') {
        const profile = await getMyTutorProfile()
        if (!profile?.id) {
          throw new Error('missing_tutor_profile')
        }
        return profile.display_name || (profile as { displayName?: string }).displayName || currentUserDisplayName
      }
      if (actorType === 'STUDENT') {
        const profile = await getMyStudentProfile()
        if (!profile?.id) {
          throw new Error('missing_student_profile')
        }
        return profile.display_name || (profile as { displayName?: string }).displayName || currentUserDisplayName
      }
    } catch {
      if (actorType === 'TUTOR') {
        throw new Error('Для связи с преподавателем нужно заполнить профиль преподавателя в личном кабинете')
      }
      if (actorType === 'STUDENT') {
        throw new Error('Для связи с преподавателем нужно заполнить профиль студента в личном кабинете')
      }
      throw new Error('Для связи с преподавателем нужно заполнить профиль в личном кабинете')
    }
    throw new Error('Для связи с преподавателем нужно выбрать роль в личном кабинете')
  }

  const mergedSubjects = (() => {
    const fromTutor = Array.isArray(tutor.subjects) ? tutor.subjects : []
    const normalizedFromTutor = fromTutor
      .map((item: { id?: string; subject_id?: string; subjectId?: string; subjectName?: string; name?: string; code?: string }) => ({
        id: item.id || item.subject_id || item.subjectId || item.code,
        name:
          item.subjectName ||
          item.name ||
          (item.subject_id && subjectNamesMap?.get(item.subject_id)) ||
          (item.subjectId && subjectNamesMap?.get(item.subjectId)) ||
          item.code,
      }))
      .filter((item: { id?: string; name?: string }) => Boolean(item.name))
    if (normalizedFromTutor.length > 0) return normalizedFromTutor
    return (tutorSubjectsPage || []).map((item) => ({
      id: item.id,
      name: subjectNamesMap?.get(item.subject_id) || item.subject_id,
      level: item.level,
    }))
  })()

  const experiencesSection =
    tutor.experiences && tutor.experiences.length > 0 ? (
      <div className="mt-6">
        <h2 className="font-semibold text-gray-900 mb-2">Опыт</h2>
        <ul className="space-y-2">
          {tutor.experiences.map((exp: TutorExperienceDto) => (
            <li key={exp.id} className="text-gray-600">
              {exp.position}
              {exp.organization ? ` – ${exp.organization}` : ''}
              {exp.start_date || exp.end_date ? (
                <span className="text-gray-500">
                  {' '}({formatDateOnly(exp.start_date)} – {exp.end_date ? formatDateOnly(exp.end_date) : 'по настоящее время'})
                </span>
              ) : null}
              {exp.description ? `: ${exp.description}` : ''}
            </li>
          ))}
        </ul>
      </div>
    ) : null

  const credentialsSection =
    tutor.credentials && tutor.credentials.length > 0 ? (
      <div className="mt-6">
        <h2 className="font-semibold text-gray-900 mb-2">Сертификаты</h2>
        <ul className="space-y-2">
          {tutor.credentials.map((c: any) => (
            <li key={c.id} className="text-gray-600">
              {c.type || 'Сертификат'}
              {c.id ? (
                <button
                  type="button"
                  onClick={async () => {
                    try {
                      await downloadCredential(c.id)
                    } catch (err) {
                      console.error('Ошибка скачивания сертификата:', err)
                      alert('Не удалось скачать сертификат')
                    }
                  }}
                  className="ml-2 text-blue-600 hover:underline"
                >
                  Скачать
                </button>
              ) : null}
            </li>
          ))}
        </ul>
      </div>
    ) : null

  return (
    <div className="py-8 max-w-5xl mx-auto px-4">
      <button onClick={goBack} className="text-indigo-600 hover:underline">← Назад к каталогу</button>
      <div className="mt-6 bg-white border border-gray-200 rounded-2xl p-5 md:p-7">
        <div className="flex flex-col sm:flex-row gap-5">
          <div className="w-20 h-20 md:w-24 md:h-24 rounded-full bg-gray-200 flex-shrink-0 overflow-hidden">
            {tutorAvatar ? (
              <img src={tutorAvatar} alt="" className="w-full h-full object-cover" />
            ) : (
              <div className="w-full h-full flex items-center justify-center text-gray-400 text-2xl">
                ?
              </div>
            )}
          </div>
          <div className="min-w-0 flex-1">
            <h1 className="text-2xl md:text-3xl font-bold text-gray-900">
              {tutorDisplayName}
            </h1>
            <div className="text-sm text-gray-600 mt-1">
              Средний рейтинг: <span className="font-medium inline-flex items-center gap-1"><span aria-hidden="true">★</span>{(rating?.avgRating ?? tutor.rating ?? 0).toFixed(1)}</span>
            </div>
            <div className="mt-2 flex flex-wrap gap-2 text-xs">
              {tutorGrades.map((item: string) => (
                <span key={item} className="px-2 py-1 rounded-full bg-blue-50 text-blue-700">{formatGrade(item)}</span>
              ))}
              {tutorStages.map((item: string) => (
                <span key={item} className="px-2 py-1 rounded-full bg-violet-50 text-violet-700">{formatStage(item)}</span>
              ))}
              {tutorExperienceYears != null && (
                <span className="px-2 py-1 rounded-full bg-emerald-50 text-emerald-700">{tutorExperienceYears} лет опыта</span>
              )}
              {tutorViewCount != null && (
                <span className="px-2 py-1 rounded-full bg-slate-50 text-slate-700">{tutorViewCount} просмотров</span>
              )}
              {tutor.orders_count != null && (
                <span className="px-2 py-1 rounded-full bg-amber-50 text-amber-700">{tutor.orders_count} проведенных занятий</span>
              )}
            </div>
            {ratingBlock}
            {mergedSubjects.length > 0 ? (
              <p className="text-gray-600 mt-2">
                Предметы: {mergedSubjects.map((subject: { name?: string }) => subject.name || '').join(', ')}
              </p>
            ) : null}
            {tutorHourlyRate != null ? (
              <p className="text-gray-700 mt-1 font-medium">Стоимость: {tutorHourlyRate} ₽/час</p>
            ) : null}
            <div className="mt-4 flex flex-wrap gap-2">
              <button
                onClick={async () => {
                  if (isCreatingConversation) return
                  if (!user?.id) {
                    navigate('/login')
                    return
                  }
                  const tutorUserId = tutor.user_id || tutor.userId || tutor.id
                  try {
                    setChatStartError(null)
                    setIsCreatingConversation(true)
                    const meDisplayName = await resolveCurrentUserDisplayName()
                    const createdConversation = await createConversation({
                      participant_ids: [user.id, tutorUserId],
                      title: tutorDisplayName,
                      type: 'DIRECT',
                      snapshots: {
                        [user.id]: { displayName: meDisplayName },
                        [String(tutorUserId)]: {
                          displayName: tutorDisplayName,
                          avatarUrl: tutorAvatar,
                        },
                      },
                    })
                    navigate(`/chat/${createdConversation.id}`)
                  } catch (error) {
                    const message = error instanceof Error ? error.message : 'Не удалось начать диалог'
                    if (message.includes('нужно заполнить профиль')) {
                      setChatStartError(message)
                    } else {
                      navigate('/chat')
                    }
                  } finally {
                    setIsCreatingConversation(false)
                  }
                }}
                disabled={isCreatingConversation}
                className="px-4 py-2 rounded-xl bg-blue-600 text-white hover:bg-blue-700 text-sm disabled:opacity-60 disabled:cursor-not-allowed"
              >
                {isCreatingConversation ? 'Создаем чат...' : 'Написать'}
              </button>
              {chatStartError && (
                <div className="w-full text-xs text-red-600 mt-1">{chatStartError}</div>
              )}
              <button
                onClick={() => window.location.assign(`/schedule?tutorId=${tutor.id}`)}
                className="px-4 py-2 rounded-xl bg-gray-100 text-gray-700 hover:bg-gray-200 text-sm"
              >
                Смотреть расписание
              </button>
            </div>
          </div>
        </div>
      </div>

      {tutor.bio ? (
        <div className="mt-6 bg-white border border-gray-200 rounded-2xl p-6">
          <h2 className="font-semibold text-gray-900 mb-2">О преподавателе</h2>
          <p className="text-gray-600 whitespace-pre-wrap">{tutor.bio}</p>
        </div>
      ) : null}

      {mergedSubjects.length > 0 && (
        <div className="mt-6 bg-white border border-gray-200 rounded-2xl p-6">
          <h2 className="font-semibold text-gray-900 mb-3">Предметы</h2>
          <div className="flex flex-wrap gap-2">
            {mergedSubjects.map((subject: { id?: string; name?: string; level?: string }) => (
              <span key={subject.id || subject.name} className="px-3 py-1 rounded-full bg-slate-50 text-slate-700 text-sm">
                {subject.name ?? 'Предмет'}
                {subject.level ? ` · ${subject.level}` : ''}
              </span>
            ))}
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mt-6">
        {experiencesSection ? (
          <div className="bg-white border border-gray-200 rounded-2xl p-6">
            <h2 className="font-semibold text-gray-900 mb-3">Портфолио: опыт</h2>
            {experiencesSection}
          </div>
        ) : (
          <div className="bg-white border border-gray-200 rounded-2xl p-6">
            <h2 className="font-semibold text-gray-900 mb-3">Портфолио: опыт</h2>
            <p className="text-gray-500">Опыт пока не добавлен</p>
          </div>
        )}

        {credentialsSection ? (
          <div className="bg-white border border-gray-200 rounded-2xl p-6">
            <h2 className="font-semibold text-gray-900 mb-3">Портфолио: документы</h2>
            {credentialsSection}
          </div>
        ) : (
          <div className="bg-white border border-gray-200 rounded-2xl p-6">
            <h2 className="font-semibold text-gray-900 mb-3">Портфолио: документы</h2>
            <p className="text-gray-500">Документы пока не добавлены</p>
          </div>
        )}
      </div>

      <div className="mt-6 bg-white border border-gray-200 rounded-2xl p-6">
        <ReviewsSection />
      </div>
    </div>
  )
}