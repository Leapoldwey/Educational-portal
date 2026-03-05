
import { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { getUserById } from '@/modules/auth/api/adminApi'
import type { UserDto } from '@/modules/auth/types/types'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { useAuth } from '@/modules/auth/api/useAuth'
import { usePreservedBack } from '@/shared/hooks/usePreservedBack'
import { getStudentByUserId } from '@/modules/student/api/studentApi'
import { getTutorByUserId } from '@/modules/tutor/api/tutorApi'

export function UserDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const goBack = usePreservedBack('/admin', 'admin:return')
  const { user: currentUser } = useAuth()
  const [userData, setUserData] = useState<UserDto | null>(null)
  const [studentProfileId, setStudentProfileId] = useState<string | null>(null)
  const [tutorProfileId, setTutorProfileId] = useState<string | null>(null)
  const [loadingProfiles, setLoadingProfiles] = useState(false)
  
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

    const loadUser = async () => {
      if (!id) return
      
      startLoading()
      clearError()
      
      try {
        const data = await getUserById(id) 
        setUserData(data)

        if (id) {
          setLoadingProfiles(true)
          try {
            const studentProfile = await getStudentByUserId(id)
            setStudentProfileId(studentProfile.id)
          } catch {
            
          }
          try {
            const tutorProfile = await getTutorByUserId(id)
            setTutorProfileId(tutorProfile.id)
          } catch {
            
          }
          setLoadingProfiles(false)
        }
      } catch (err) {
        handleError(err)
      } finally {
        stopLoading()
      }
    }

    loadUser()
  }, [id, isAdmin, navigate])

  if (!isAdmin) {
    return null
  }

  if (isLoading) {
    return <div className="container mx-auto p-4">Загрузка данных пользователя...</div>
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
          Назад к списку пользователей
        </button>
      </div>
    )
  }

  if (!userData) {
    return (
      <div className="container mx-auto p-4">
        <div className="bg-yellow-100 border border-yellow-400 text-yellow-700 px-4 py-3 rounded">
          Пользователь не найден
        </div>
      </div>
    )
  }

  const handleBack = () => {
    goBack()
  }

  return (
    <div className="container mx-auto p-4">
      <div className="flex justify-between items-center mb-6">
        <h1 className="text-2xl font-bold">Просмотр пользователя</h1>
        <button
          onClick={handleBack}
          className="px-4 py-2 bg-gray-200 text-gray-700 rounded hover:bg-gray-300"
        >
          Назад
        </button>
      </div>

      <div className="bg-white shadow rounded-lg p-6">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <h3 className="text-sm font-medium text-gray-500">ID</h3>
            <p className="mt-1 font-mono text-sm">{userData.id}</p>
          </div>
          <div>
            <h3 className="text-sm font-medium text-gray-500">Email</h3>
            <p className="mt-1">{userData.email}</p>
          </div>
          <div>
            <h3 className="text-sm font-medium text-gray-500">Статус</h3>
            <p className="mt-1">
              <span className={`px-2 py-1 rounded text-xs ${
                userData.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                userData.status === 'DISABLED' ? 'bg-red-100 text-red-800' :
                'bg-gray-100 text-gray-800'
              }`}>
                {userData.status === 'ACTIVE' ? 'Активен' : 
                 userData.status === 'DISABLED' ? 'Отключен' : 
                 userData.status}
              </span>
            </p>
          </div>
          <div>
            <h3 className="text-sm font-medium text-gray-500">Дата создания</h3>
            <p className="mt-1">
              {new Date(userData.created_at).toLocaleDateString('ru-RU')}
            </p>
          </div>
          <div className="md:col-span-2">
            <h3 className="text-sm font-medium text-gray-500">Роли</h3>
            <div className="mt-1 flex flex-wrap gap-2">
              {(userData.roles || []).map((role) => (
                <span
                  key={role}
                  className="px-3 py-1 bg-blue-100 text-blue-800 rounded-full text-sm"
                >
                  {role}
                </span>
              ))}
            </div>
          </div>
        </div>

        <div className="mt-8 pt-6 border-t border-gray-200">
          <div className="mb-4">
            <h3 className="text-sm font-medium text-gray-500 mb-2">Профили</h3>
            <div className="flex flex-wrap gap-2">
              {loadingProfiles ? (
                <span className="text-sm text-gray-500">Загрузка профилей...</span>
              ) : (
                <>
                  {studentProfileId ? (
                    <button
                      onClick={() => navigate(`/admin/students/${studentProfileId}`)}
                      className="px-4 py-2 bg-green-500 text-white rounded hover:bg-green-600"
                    >
                      Профиль студента
                    </button>
                  ) : (
                    <span className="px-4 py-2 bg-gray-100 text-gray-500 rounded text-sm">
                      Профиль студента не найден
                    </span>
                  )}
                  {tutorProfileId ? (
                    <button
                      onClick={() => navigate(`/tutors/${tutorProfileId}`)}
                      className="px-4 py-2 bg-purple-500 text-white rounded hover:bg-purple-600"
                    >
                      Профиль преподавателя
                    </button>
                  ) : (
                    <span className="px-4 py-2 bg-gray-100 text-gray-500 rounded text-sm">
                      Профиль преподавателя не найден
                    </span>
                  )}
                </>
              )}
            </div>
          </div>
          <div className="flex space-x-3">
            <button
              onClick={() => navigate(`/admin/users/${id}/edit`)}
              className="px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600"
            >
              Редактировать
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
    </div>
  )
}