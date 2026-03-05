import { useEffect, useState } from 'react'
import { useSearchParams, useLocation } from 'react-router-dom'
import { getSubjectsPage } from '@/modules/tutor/api/tutorApi'
import type { PageSubjectDto } from '@/modules/tutor/types/types'
import { Pagination } from '@/shared/components/Pagination'
import { PageSizeSelector } from '@/shared/components/PageSizeSelector'
import { PreservedLink } from '@/shared/components/PreservedLink'

export function SubjectsPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const location = useLocation()
  const [subjectsPage, setSubjectsPage] = useState<PageSubjectDto | null>(null)
  const currentPage = parseInt(searchParams.get('page') || '0', 10)
  const pageSize = parseInt(searchParams.get('size') || '12', 10)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    loadSubjects(currentPage, pageSize)
  }, [currentPage, pageSize])

  useEffect(() => {
    const current = location.pathname + location.search
    sessionStorage.setItem('subjects:return', current)
  }, [location.pathname, location.search])

  const loadSubjects = async (page: number, size: number) => {
    try {
      setLoading(true)
      const data = await getSubjectsPage({ page, size })
      setSubjectsPage(data)
      setError(null)
    } catch (err) {
      console.error('Ошибка загрузки предметов:', err)
      setError('Не удалось загрузить список предметов. Попробуйте позже.')
    } finally {
      setLoading(false)
    }
  }

  if (loading) {
    return (
      <div className="container mx-auto p-4">
        <h1 className="text-3xl font-bold mb-6">Предметы</h1>
        <div className="text-gray-500">Загрузка...</div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="container mx-auto p-4">
        <h1 className="text-3xl font-bold mb-6">Предметы</h1>
        <div className="bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded">
          {error}
        </div>
        <button
          onClick={() => loadSubjects(0, pageSize)}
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
        <h1 className="text-3xl font-bold text-gray-900">Предметы</h1>
        <p className="text-gray-500 mt-1">Выберите направление и найдите подходящего преподавателя</p>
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
          Показано {subjectsPage?.content?.length || 0} из {subjectsPage?.totalElements || 0} предметов
        </span>
      </div>

      {subjectsPage?.content?.length === 0 ? (
        <div className="bg-gray-50 rounded-lg p-8 text-center">
          <p className="text-gray-500">Пока нет доступных предметов</p>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-4 md:gap-6">
            {subjectsPage?.content?.map((subject) => (
              <div
                key={subject.id}
                className="bg-white border border-gray-200 rounded-2xl p-5 hover:shadow-sm transition-shadow"
              >
                <PreservedLink
                  to={`/tutors?q=${encodeURIComponent(subject.name)}&page=0`}
                  className="text-lg font-semibold text-blue-700 hover:underline"
                >
                  {subject.name}
                </PreservedLink>
              </div>
            ))}
          </div>

          {subjectsPage && subjectsPage.totalPages > 1 && (
            <div className="mt-8">
              <Pagination
                currentPage={currentPage}
                totalPages={subjectsPage.totalPages}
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
