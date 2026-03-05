import { useEffect, useState } from 'react'
import { useSearchParams, useLocation } from 'react-router-dom'
import { getTutorsPage, searchTutors, type TutorGrade, type TutorSearchSort, type TutorStage } from '@/modules/tutor/api/tutorApi'
import { getTutorRating } from '@/modules/review/api/reviewApi'
import { getMyProfile as getMyStudentProfile, getMyPreferences } from '@/modules/student/api/studentApi'
import { useAuth } from '@/modules/auth/api/useAuth'
import { getActorType } from '@/shared/utils/actorType'
import { Pagination } from '@/shared/components/Pagination'
import { PageSizeSelector } from '@/shared/components/PageSizeSelector'
import { PreservedLink } from '@/shared/components/PreservedLink'
import { formatGrade, formatStage } from '@/shared/utils/tutorLabels'

export function TutorsPage() {
  const { isAuthenticated } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const location = useLocation()
  const [tutorsPage, setTutorsPage] = useState<{ content: any[]; totalPages: number; totalElements: number } | null>(null)
  const qParam = searchParams.get('q') || searchParams.get('subject') || ''
  const gradeParam = (searchParams.get('grade') as TutorGrade | '') || ''
  const stageParam = (searchParams.get('stage') as TutorStage | '') || ''
  const sortParam = (searchParams.get('sort') as TutorSearchSort) || 'RELEVANCE'
  const minRateParam = searchParams.get('minRate') || ''
  const maxRateParam = searchParams.get('maxRate') || ''
  const minExperienceParam = searchParams.get('minExperience') || ''
  const [query, setQuery] = useState(qParam)
  const [grade, setGrade] = useState<TutorGrade | ''>(gradeParam)
  const [stage, setStage] = useState<TutorStage | ''>(stageParam)
  const [sort, setSort] = useState<TutorSearchSort>(
    sortParam,
  )
  const [minRate, setMinRate] = useState(minRateParam)
  const [maxRate, setMaxRate] = useState(maxRateParam)
  const [minExperience, setMinExperience] = useState(minExperienceParam)
  const currentPage = parseInt(searchParams.get('page') || '0', 10)
  const pageSize = parseInt(searchParams.get('size') || '12', 10)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    setQuery(qParam)
    setGrade(gradeParam)
    setStage(stageParam)
    setSort(sortParam)
    setMinRate(minRateParam)
    setMaxRate(maxRateParam)
    setMinExperience(minExperienceParam)
  }, [qParam, gradeParam, stageParam, sortParam, minRateParam, maxRateParam, minExperienceParam])

  useEffect(() => {
    if (!isAuthenticated || getActorType() !== 'STUDENT') return
    const hasPriceInUrl = minRateParam !== '' || maxRateParam !== ''
    if (hasPriceInUrl) return
    let cancelled = false
    getMyStudentProfile()
      .then((profile) => {
        if (!profile?.id || cancelled) return
        return getMyPreferences(profile.id)
      })
      .then((prefs) => {
        if (!prefs || cancelled) return
        const min = prefs.min_price != null ? String(prefs.min_price) : ''
        const max = prefs.max_price != null ? String(prefs.max_price) : ''
        if (min === '' && max === '') return
        const next = new URLSearchParams(searchParams)
        if (min) next.set('minRate', min)
        if (max) next.set('maxRate', max)
        setSearchParams(next, { replace: true })
        setMinRate(min)
        setMaxRate(max)
      })
      .catch(() => {})
    return () => { cancelled = true }
  }, [isAuthenticated])

  useEffect(() => {
    void loadTutors(currentPage, pageSize)
  }, [currentPage, pageSize, qParam, gradeParam, stageParam, sortParam, minRateParam, maxRateParam, minExperienceParam])

  useEffect(() => {
    const current = location.pathname + location.search
    sessionStorage.setItem('tutors:return', current)
  }, [location.pathname, location.search])

  const loadTutors = async (page: number, size: number) => {
    try {
      setLoading(true)
      const hasFilters =
        Boolean(qParam.trim()) ||
        Boolean(gradeParam) ||
        Boolean(stageParam) ||
        Boolean(minRateParam) ||
        Boolean(maxRateParam) ||
        Boolean(minExperienceParam) ||
        sortParam !== 'RELEVANCE'
      const data = hasFilters
        ? await searchTutors({
            query: qParam.trim() || undefined,
            grade: gradeParam || undefined,
            stage: stageParam || undefined,
            min_hourly_rate: minRateParam ? Number(minRateParam) : undefined,
            max_hourly_rate: maxRateParam ? Number(maxRateParam) : undefined,
            min_experience_years: minExperienceParam ? Number(minExperienceParam) : undefined,
            sort: sortParam,
            page,
            size,
          })
        : await getTutorsPage(page, size)
      const enrichedContent = await Promise.all(
        (data.content || []).map(async (tutor) => {
          const existsRating =
            tutor.avg_rating != null ||
            tutor.avgRating != null ||
            tutor.average_rating != null ||
            tutor.rating != null ||
            tutor.tutor_aggregate?.avg_rating != null ||
            tutor.tutorAggregate?.avgRating != null
          if (existsRating || !tutor.id) return tutor
          try {
            const rating = await getTutorRating(tutor.id)
            return {
              ...tutor,
              avg_rating: rating.avgRating,
            }
          } catch {
            return tutor
          }
        }),
      )
      setTutorsPage({
        ...data,
        content: enrichedContent,
      })
      setError(null)
    } catch (err) {
      console.error('Ошибка загрузки преподавателей:', err)
      setError('Не удалось загрузить список преподавателей. Попробуйте позже.')
    } finally {
      setLoading(false)
    }
  }

  const applyFilters = () => {
    const next = new URLSearchParams(searchParams)
    if (query.trim()) next.set('q', query.trim())
    else next.delete('q')
    if (grade) next.set('grade', grade)
    else next.delete('grade')
    if (stage) next.set('stage', stage)
    else next.delete('stage')
    if (minRate) next.set('minRate', minRate)
    else next.delete('minRate')
    if (maxRate) next.set('maxRate', maxRate)
    else next.delete('maxRate')
    if (minExperience) next.set('minExperience', minExperience)
    else next.delete('minExperience')
    next.set('sort', sort)
    next.set('page', '0')
    setSearchParams(next)
  }

  const resetFilters = () => {
    setQuery('')
    setGrade('')
    setStage('')
    setSort('RELEVANCE')
    setMinRate('')
    setMaxRate('')
    setMinExperience('')
    const next = new URLSearchParams(searchParams)
    ;['q', 'subject', 'grade', 'stage', 'minRate', 'maxRate', 'minExperience', 'sort'].forEach((k) => next.delete(k))
    next.set('page', '0')
    setSearchParams(next)
  }

  if (loading) {
    return (
      <div className="container mx-auto p-4 md:py-8">
        <h1 className="text-3xl font-bold mb-6">Преподаватели</h1>
        <div className="text-gray-500">Загрузка...</div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="container mx-auto p-4">
        <h1 className="text-3xl font-bold mb-6">Преподаватели</h1>
        <div className="bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded">
          {error}
        </div>
        <button
          onClick={() => void loadTutors(0, pageSize)}
          className="mt-4 px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600"
        >
          Попробовать снова
        </button>
      </div>
    )
  }

  return (
    <div className="container mx-auto p-4 md:py-8">
      <div className="mb-6">
        <h1 className="text-3xl font-bold text-gray-900">Преподаватели</h1>
        <p className="text-gray-500 mt-1">Подберите преподавателя по предмету, ставке, уровню и опыту</p>
      </div>
      <div className="bg-white border border-gray-200 rounded-2xl p-4 md:p-5 mb-6">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-3">
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Поиск по имени/предмету"
            className="w-full rounded-xl border border-gray-200 px-3 py-2 text-sm"
          />
          <select
            value={grade}
            onChange={(e) => setGrade(e.target.value as TutorGrade | '')}
            className="w-full rounded-xl border border-gray-200 px-3 py-2 text-sm"
          >
            <option value="">Любая категория</option>
            <option value="SCHOOL">Школа</option>
            <option value="UNIVERSITY">Университет</option>
          </select>
          <select
            value={stage}
            onChange={(e) => setStage(e.target.value as TutorStage | '')}
            className="w-full rounded-xl border border-gray-200 px-3 py-2 text-sm"
          >
            <option value="">Любой этап</option>
            <option value="BEGINNER">Beginner (1-4 классы)</option>
            <option value="MIDDLE">Middle (5-9 классы)</option>
            <option value="ADVANCED">Advanced (10-11 классы)</option>
          </select>
          <select
            value={sort}
            onChange={(e) => setSort(e.target.value as TutorSearchSort)}
            className="w-full rounded-xl border border-gray-200 px-3 py-2 text-sm"
          >
            <option value="RELEVANCE">По релевантности</option>
            <option value="RATING_DESC">По рейтингу</option>
            <option value="PRICE_ASC">Цена: по возрастанию</option>
            <option value="PRICE_DESC">Цена: по убыванию</option>
            <option value="EXPERIENCE_DESC">По опыту</option>
          </select>
          <input
            type="number"
            min={0}
            value={minRate}
            onChange={(e) => setMinRate(e.target.value)}
            placeholder="Цена от"
            className="w-full rounded-xl border border-gray-200 px-3 py-2 text-sm"
          />
          <input
            type="number"
            min={0}
            value={maxRate}
            onChange={(e) => setMaxRate(e.target.value)}
            placeholder="Цена до"
            className="w-full rounded-xl border border-gray-200 px-3 py-2 text-sm"
          />
          <input
            type="number"
            min={0}
            value={minExperience}
            onChange={(e) => setMinExperience(e.target.value)}
            placeholder="Опыт от (лет)"
            className="w-full rounded-xl border border-gray-200 px-3 py-2 text-sm"
          />
        </div>
        <div className="mt-4 flex flex-wrap gap-2">
          <button
            type="button"
            onClick={applyFilters}
            className="px-4 py-2 rounded-xl bg-blue-600 text-white text-sm hover:bg-blue-700"
          >
            Применить
          </button>
          <button
            type="button"
            onClick={resetFilters}
            className="px-4 py-2 rounded-xl border border-gray-200 text-sm hover:bg-gray-50"
          >
            Сбросить
          </button>
        </div>
      </div>
      <div className="flex justify-between items-center mb-6">
        <PageSizeSelector
          pageSize={pageSize}
          onPageSizeChange={(size) => {
            const newParams = new URLSearchParams(searchParams)
            newParams.set('size', size.toString())
            newParams.set('page', '0')
            setSearchParams(newParams)
          }}
        />
        <span className="text-sm text-gray-600">
          Показано {tutorsPage?.content?.length || 0} из {tutorsPage?.totalElements || 0} преподавателей
        </span>
      </div>

      {tutorsPage?.content?.length === 0 ? (
        <div className="bg-gray-50 rounded-lg p-8 text-center">
          <p className="text-gray-500">Пока нет доступных преподавателей</p>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-4 md:gap-6">
            {tutorsPage?.content?.map((tutor) => {
              const tutorRatingRaw =
                tutor.avg_rating ??
                tutor.avgRating ??
                tutor.average_rating ??
                tutor.rating ??
                tutor.tutor_aggregate?.avg_rating ??
                tutor.tutor_aggregate?.avgRating ??
                tutor.tutorAggregate?.avg_rating ??
                tutor.tutorAggregate?.avgRating ??
                tutor.tutor_aggregate?.rating?.avg_rating ??
                tutor.tutorAggregate?.rating?.avgRating
              const tutorRating =
                tutorRatingRaw == null || tutorRatingRaw === ''
                  ? null
                  : Number.isFinite(Number(tutorRatingRaw))
                    ? Number(tutorRatingRaw)
                    : null
              const tutorExperienceYears = tutor.experience_years ?? tutor.experienceYears
              const tutorGrade = Array.isArray(tutor.grade) ? tutor.grade[0] : tutor.grade
              const tutorStage = Array.isArray(tutor.stage) ? tutor.stage[0] : tutor.stage
              const tutorHourlyRate = tutor.hourly_rate ?? tutor.hourlyRate
              const subjectNames =
                tutor.subject_names ??
                tutor.subjectNames ??
                tutor.tutor_aggregate?.subject_names ??
                tutor.tutorAggregate?.subjectNames
              return (
              <div
                key={tutor.id}
                className="bg-white border border-gray-200 rounded-2xl p-5 hover:shadow-sm transition-shadow"
              >
                <div className="flex items-start justify-between gap-2">
                  <h3 className="text-lg font-semibold text-gray-900">
                    {tutor.display_name || tutor.displayName || 'Преподаватель'}
                  </h3>
                  {typeof tutorRating === 'number' && (
                    <span className="inline-flex items-center gap-1 text-xs bg-amber-50 text-amber-700 rounded-full px-2 py-1">
                      <span aria-hidden="true">★</span>
                      <span>{tutorRating.toFixed(1)}</span>
                    </span>
                  )}
                </div>
                <div className="mt-3 flex flex-wrap gap-2 text-xs">
                  {tutorGrade && <span className="px-2 py-1 rounded-full bg-blue-50 text-blue-700">{formatGrade(tutorGrade)}</span>}
                  {tutorStage && <span className="px-2 py-1 rounded-full bg-violet-50 text-violet-700">{formatStage(tutorStage)}</span>}
                  {tutorExperienceYears != null && (
                    <span className="px-2 py-1 rounded-full bg-emerald-50 text-emerald-700">{tutorExperienceYears} лет опыта</span>
                  )}
                </div>
                {Array.isArray(subjectNames) && subjectNames.length > 0 && (
                  <p className="text-sm text-gray-600 mt-3 line-clamp-2">
                    {subjectNames.join(', ')}
                  </p>
                )}
                {tutorHourlyRate != null && (
                  <p className="text-sm text-gray-700 mt-2">
                    <span className="font-medium">Ставка:</span> {tutorHourlyRate} ₽/час
                  </p>
                )}
                <div className="mt-4 flex justify-between items-center">
                  <PreservedLink
                    to={`/tutors/${tutor.id}`}
                    className="px-4 py-2 bg-blue-600 text-white rounded-xl hover:bg-blue-700 text-sm"
                  >
                    Открыть профиль
                  </PreservedLink>
                </div>
              </div>
            )})}
          </div>

          {tutorsPage && tutorsPage.totalPages > 1 && (
            <div className="mt-8">
              <Pagination
                currentPage={currentPage}
                totalPages={tutorsPage.totalPages}
                onPageChange={(page) => {
                  const newParams = new URLSearchParams(searchParams)
                  newParams.set('page', page.toString())
                  setSearchParams(newParams)
                }}
              />
            </div>
          )}
        </>
      )}
    </div>
  )
}