import { useEffect, useState } from 'react'
import { useSearchParams, useNavigate } from 'react-router-dom'
import { useAuth } from '@/modules/auth/api/useAuth'
import { searchStudentsByName, getStudentById, activateStudent, hardDeleteStudent, type StudentProfileDto, type StudentProfileForSearching } from '@/modules/student/api/studentApi'
import { Pagination } from '@/shared/components/Pagination'
import { PageSizeSelector } from '@/shared/components/PageSizeSelector'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { PreservedLink } from '@/shared/components/PreservedLink'
import { formatDateTime } from '@/shared/utils/formatters'

function DeleteConfirmModal({
  isOpen,
  onClose,
  onConfirm,
  title,
  message
}: {
  isOpen: boolean
  onClose: () => void
  onConfirm: () => void
  title: string
  message: string
}) {
  if (!isOpen) return null

  return (
    <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
      <div className="bg-white rounded-lg p-6 max-w-md w-full mx-4">
        <h3 className="text-lg font-semibold mb-2">{title}</h3>
        <p className="text-gray-600 mb-4">{message}</p>
        <div className="flex justify-end space-x-3">
          <button
            onClick={onClose}
            className="px-4 py-2 border border-gray-300 rounded hover:bg-gray-50"
          >
            Отмена
          </button>
          <button
            onClick={() => {
              onConfirm()
              onClose()
            }}
            className="px-4 py-2 bg-red-600 text-white rounded hover:bg-red-700"
          >
            Удалить
          </button>
        </div>
      </div>
    </div>
  )
}

export function AdminStudentsPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const [students, setStudents] = useState<StudentProfileForSearching[]>([])
  const [studentsFullData, setStudentsFullData] = useState<Map<string, StudentProfileDto>>(new Map())
  const [totalElements, setTotalElements] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [nameSearch, setNameSearch] = useState(searchParams.get('name') || '')
  const [studentToDelete, setStudentToDelete] = useState<StudentProfileForSearching | null>(null)
  const { error, isLoading, handleError, clearError, startLoading, stopLoading } = useErrorHandler()

  const pageNum = parseInt(searchParams.get('page') || '0')
  const nameFilter = (searchParams.get('name') || '').trim()
  const [pageSize, setPageSize] = useState(10)

  const userRoles = user?.roles || []
  const isAdmin = userRoles.includes('ROLE_ADMIN') || userRoles.includes('ROLE_SUPERADMIN')

  const loadStudents = async (page: number, size: number, name?: string) => {
    try {
      startLoading()
      clearError()
      const data = name && name.trim()
        ? await searchStudentsByName(name.trim(), page, size)
        : await searchStudentsByName('', page, size)
      setStudents(data.content || [])
      setTotalElements(data.totalElements || 0)
      setTotalPages(data.totalPages || 0)

      const fullDataMap = new Map<string, StudentProfileDto>()
      for (const student of data.content || []) {
        try {
          const fullData = await getStudentById(student.student_id)
          fullDataMap.set(student.student_id, fullData)
        } catch {
          
        }
      }
      setStudentsFullData(fullDataMap)
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  const handlePageChange = (page: number) => {
    const newParams = new URLSearchParams(searchParams)
    newParams.set('page', page.toString())
    setSearchParams(newParams)
  }

  const handleSearch = () => {
    const params = new URLSearchParams(searchParams)
    if (nameSearch.trim()) {
      params.set('name', nameSearch.trim())
    } else {
      params.delete('name')
    }
    params.set('page', '0')
    setSearchParams(params)
  }

  useEffect(() => {
    if (!isAdmin) {
      navigate('/')
      return
    }
    loadStudents(pageNum, pageSize, nameFilter)
  }, [isAdmin, pageNum, pageSize, nameFilter, navigate])

  useEffect(() => {
    setNameSearch(nameFilter)
  }, [nameFilter])

  if (!isAdmin) {
    return null
  }

  if (isLoading) {
    return <div className="container mx-auto p-4">Загрузка данных...</div>
  }

  if (error) {
    return (
      <div className="container mx-auto p-4">
        <div className="bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded mb-4">
          {error}
        </div>
        <button
          onClick={() => {
            setSearchParams(new URLSearchParams())
          }}
          className="px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600"
        >
          Попробовать снова
        </button>
      </div>
    )
  }

  return (
    <div className="container mx-auto px-4 py-6">
      <div className="flex justify-between items-center mb-6">
        <h1 className="text-3xl font-bold">Управление студентами</h1>
        <PreservedLink
          to="/admin"
          className="px-4 py-2 bg-gray-200 text-gray-700 rounded hover:bg-gray-300"
        >
          Назад к админ-панели
        </PreservedLink>
      </div>

      <DeleteConfirmModal
        isOpen={!!studentToDelete}
        onClose={() => setStudentToDelete(null)}
        onConfirm={async () => {
          if (!studentToDelete) return
          try {
            await hardDeleteStudent(studentToDelete.student_id)
            await loadStudents(pageNum, pageSize, nameFilter)
            clearError()
          } catch (err) {
            handleError(err)
          } finally {
            setStudentToDelete(null)
          }
        }}
        title="Удаление студента"
        message={`Вы уверены, что хотите удалить профиль студента "${studentToDelete?.display_name || studentToDelete?.student_id}"?`}
      />

      {error && (
        <div className="mb-6 bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded">
          {error}
        </div>
      )}

      <div className="bg-white shadow rounded-lg p-4 mb-6">
        <div className="mb-4 flex flex-col md:flex-row gap-2">
          <input
            type="text"
            value={nameSearch}
            onChange={(e) => setNameSearch(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter') {
                handleSearch()
              }
            }}
            placeholder="Поиск студента по имени"
            className="w-full md:max-w-md px-3 py-2 border border-gray-300 rounded-lg"
          />
          <button
            onClick={handleSearch}
            className="px-4 py-2 bg-gray-900 text-white rounded-lg hover:bg-black"
          >
            Найти
          </button>
          <button
            onClick={() => {
              setNameSearch('')
              const params = new URLSearchParams(searchParams)
              params.delete('name')
              params.set('page', '0')
              setSearchParams(params)
            }}
            className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
          >
            Сброс
          </button>
        </div>

        <div className="flex justify-between items-center mb-4">
          <PageSizeSelector
            pageSize={pageSize}
            onPageSizeChange={(size) => {
              setPageSize(size)
              handlePageChange(0)
            }}
          />
          <span className="text-sm text-gray-600">
            Показано {students.length} из {totalElements} студентов
          </span>
        </div>

        {students.length === 0 ? (
          <div className="bg-gray-50 rounded-lg p-6 text-center text-gray-500">
            Студенты не найдены
          </div>
        ) : (
          <>
            <div className="md:hidden space-y-3">
              {students.map((student) => (
                <div key={student.student_id} className="border rounded-lg p-3 bg-white">
                  <div className="text-sm text-gray-500">Имя</div>
                  <div className="font-medium">{student.display_name || 'Без имени'}</div>
                  <div className="mt-2 text-sm text-gray-500">ID</div>
                  <div className="font-mono text-sm break-all">{student.student_id}</div>
                  <div className="mt-2 text-sm text-gray-500">Статус</div>
                  <div className="mt-1">
                    {(() => {
                      const fullData = studentsFullData.get(student.student_id)
                      return (
                        <span className={`px-2 py-1 rounded text-xs ${
                          fullData?.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                          fullData?.status === 'DISABLED' ? 'bg-red-100 text-red-800' :
                          'bg-gray-100 text-gray-800'
                        }`}>
                          {fullData?.status === 'ACTIVE' ? 'Активен' :
                           fullData?.status === 'DISABLED' ? 'Отключен' :
                           fullData?.status || 'Неизвестно'}
                        </span>
                      )
                    })()}
                  </div>
                  <div className="mt-2 text-sm text-gray-500">Дата создания</div>
                  <div className="mt-1 text-xs">
                    {(() => {
                      const fullData = studentsFullData.get(student.student_id)
                      return fullData?.created_at ? formatDateTime(fullData.created_at) : '—'
                    })()}
                  </div>
                  <div className="mt-3 flex flex-wrap gap-2">
                    <PreservedLink
                      to={`/admin/students/${student.student_id}`}
                      className="px-3 py-1 bg-gray-100 text-gray-700 rounded text-sm hover:bg-gray-200"
                    >
                      Просмотр
                    </PreservedLink>
                    <button
                      onClick={async () => {
                        try {
                          await activateStudent(student.student_id)
                          await loadStudents(pageNum, pageSize, nameFilter)
                          clearError()
                        } catch (err) {
                          handleError(err)
                        }
                      }}
                      className="px-3 py-1 bg-blue-100 text-blue-700 rounded text-sm hover:bg-blue-200"
                    >
                      Активировать
                    </button>
                    <button
                      onClick={() => setStudentToDelete(student)}
                      className="px-3 py-1 bg-red-100 text-red-700 rounded text-sm hover:bg-red-200"
                    >
                      Удалить
                    </button>
                  </div>
                </div>
              ))}
            </div>

            <div className="overflow-x-auto hidden md:block">
              <table className="min-w-full">
                <thead>
                  <tr className="bg-gray-50">
                    <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Имя</th>
                    <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">ID</th>
                    <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Статус</th>
                    <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Дата создания</th>
                    <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Действия</th>
                  </tr>
                </thead>
                <tbody>
                  {students.map((student) => (
                    <tr key={student.student_id} className="border-t hover:bg-gray-50">
                      <td className="px-4 py-3">{student.display_name || 'Без имени'}</td>
                      <td className="px-4 py-3 font-mono text-sm">{student.student_id}</td>
                      <td className="px-4 py-3">
                        {(() => {
                          const fullData = studentsFullData.get(student.student_id)
                          return (
                            <span className={`px-2 py-1 rounded text-xs ${
                              fullData?.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                              fullData?.status === 'DISABLED' ? 'bg-red-100 text-red-800' :
                              'bg-gray-100 text-gray-800'
                            }`}>
                              {fullData?.status === 'ACTIVE' ? 'Активен' :
                               fullData?.status === 'DISABLED' ? 'Отключен' :
                               fullData?.status || 'Неизвестно'}
                            </span>
                          )
                        })()}
                      </td>
                      <td className="px-4 py-3 text-sm">
                        {(() => {
                          const fullData = studentsFullData.get(student.student_id)
                          return fullData?.created_at ? formatDateTime(fullData.created_at) : '—'
                        })()}
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex space-x-2">
                          <PreservedLink
                            to={`/admin/students/${student.student_id}`}
                            className="px-3 py-1 bg-gray-100 text-gray-700 rounded text-sm hover:bg-gray-200"
                          >
                            Просмотр
                          </PreservedLink>
                          <button
                            onClick={async () => {
                              try {
                                await activateStudent(student.student_id)
                                await loadStudents(pageNum, pageSize, nameFilter)
                                clearError()
                              } catch (err) {
                                handleError(err)
                              }
                            }}
                            className="px-3 py-1 bg-blue-100 text-blue-700 rounded text-sm hover:bg-blue-200"
                          >
                            Активировать
                          </button>
                          <button
                            onClick={() => setStudentToDelete(student)}
                            className="px-3 py-1 bg-red-100 text-red-700 rounded text-sm hover:bg-red-200"
                          >
                            Удалить
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {totalPages > 1 && (
              <div className="mt-4">
                <Pagination
                  currentPage={pageNum}
                  totalPages={totalPages}
                  onPageChange={handlePageChange}
                />
              </div>
            )}
          </>
        )}
      </div>
    </div>
  )
}
