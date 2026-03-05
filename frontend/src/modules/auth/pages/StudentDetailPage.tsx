import { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { getStudentById, activateStudent, hardDeleteStudent, type StudentProfileDto } from '@/modules/student/api/studentApi'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { useAuth } from '@/modules/auth/api/useAuth'
import { usePreservedBack } from '@/shared/hooks/usePreservedBack'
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

export function StudentDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const goBack = usePreservedBack('/admin/students', 'admin:return')
  const { user: currentUser } = useAuth()
  const [studentData, setStudentData] = useState<StudentProfileDto | null>(null)
  const [studentToDelete, setStudentToDelete] = useState<StudentProfileDto | null>(null)
  
  const { 
    error, 
    isLoading, 
    handleError, 
    clearError, 
    startLoading, 
    stopLoading 
  } = useErrorHandler()

  const userRoles = currentUser?.roles || []
  const isAdmin = userRoles.includes('ROLE_ADMIN') || userRoles.includes('ROLE_SUPERADMIN')

  useEffect(() => {
    if (!isAdmin) {
      navigate('/')
      return
    }

    const loadStudent = async () => {
      if (!id) return
      
      startLoading()
      clearError()
      
      try {
        const data = await getStudentById(id)
        setStudentData(data)
      } catch (err) {
        handleError(err)
      } finally {
        stopLoading()
      }
    }

    loadStudent()
  }, [id, isAdmin, navigate])

  if (!isAdmin) {
    return null
  }

  if (isLoading) {
    return <div className="container mx-auto p-4">Загрузка данных студента...</div>
  }

  if (error) {
    return (
      <div className="container mx-auto p-4">
        <div className="bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded mb-4">
          {error}
        </div>
        <button
          onClick={goBack}
          className="px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600"
        >
          Назад к списку студентов
        </button>
      </div>
    )
  }

  if (!studentData) {
    return (
      <div className="container mx-auto p-4">
        <div className="bg-yellow-100 border border-yellow-400 text-yellow-700 px-4 py-3 rounded">
          Студент не найден
        </div>
      </div>
    )
  }

  return (
    <div className="container mx-auto p-4">
      <DeleteConfirmModal
        isOpen={!!studentToDelete}
        onClose={() => setStudentToDelete(null)}
        onConfirm={async () => {
          if (!studentToDelete) return
          try {
            await hardDeleteStudent(studentToDelete.id)
            goBack()
          } catch (err) {
            handleError(err)
          } finally {
            setStudentToDelete(null)
          }
        }}
        title="Удаление студента"
        message={`Вы уверены, что хотите удалить профиль студента "${studentToDelete?.display_name || studentToDelete?.id}"?`}
      />

      <div className="flex justify-between items-center mb-6">
        <h1 className="text-2xl font-bold">Просмотр студента</h1>
        <button
          onClick={goBack}
          className="px-4 py-2 bg-gray-200 text-gray-700 rounded hover:bg-gray-300"
        >
          Назад
        </button>
      </div>

      <div className="bg-white shadow rounded-lg p-6">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <h3 className="text-sm font-medium text-gray-500">ID</h3>
            <p className="mt-1 font-mono text-sm">{studentData.id}</p>
          </div>
          <div>
            <h3 className="text-sm font-medium text-gray-500">Имя</h3>
            <p className="mt-1">{studentData.display_name || 'Без имени'}</p>
          </div>
          <div>
            <h3 className="text-sm font-medium text-gray-500">Статус</h3>
            <p className="mt-1">
              <span className={`px-2 py-1 rounded text-xs ${
                studentData.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                studentData.status === 'DISABLED' ? 'bg-red-100 text-red-800' :
                'bg-gray-100 text-gray-800'
              }`}>
                {studentData.status === 'ACTIVE' ? 'Активен' : 
                 studentData.status === 'DISABLED' ? 'Отключен' : 
                 studentData.status || 'Неизвестно'}
              </span>
            </p>
          </div>
          <div>
            <h3 className="text-sm font-medium text-gray-500">Дата создания</h3>
            <p className="mt-1">
              {formatDateTime(studentData.created_at)}
            </p>
          </div>
          {studentData.phone && (
            <div>
              <h3 className="text-sm font-medium text-gray-500">Телефон</h3>
              <p className="mt-1">{studentData.phone}</p>
            </div>
          )}
          {studentData.birth_date && (
            <div>
              <h3 className="text-sm font-medium text-gray-500">Дата рождения</h3>
              <p className="mt-1">{studentData.birth_date}</p>
            </div>
          )}
          {studentData.gender && (
            <div>
              <h3 className="text-sm font-medium text-gray-500">Пол</h3>
              <p className="mt-1">{studentData.gender}</p>
            </div>
          )}
          {studentData.bio && (
            <div className="md:col-span-2">
              <h3 className="text-sm font-medium text-gray-500">Биография</h3>
              <p className="mt-1">{studentData.bio}</p>
            </div>
          )}
        </div>

        <div className="mt-8 pt-6 border-t border-gray-200 flex space-x-3">
          <button
            onClick={async () => {
              try {
                await activateStudent(studentData.id)
                const refreshed = await getStudentById(studentData.id)
                setStudentData(refreshed)
                clearError()
              } catch (err) {
                handleError(err)
              }
            }}
            className="px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600"
          >
            Активировать
          </button>
          <button
            onClick={() => setStudentToDelete(studentData)}
            className="px-4 py-2 bg-red-500 text-white rounded hover:bg-red-600"
          >
            Удалить
          </button>
          <button
            onClick={goBack}
            className="px-4 py-2 border border-gray-300 text-gray-700 rounded hover:bg-gray-50"
          >
            Отмена
          </button>
        </div>
      </div>
    </div>
  )
}
