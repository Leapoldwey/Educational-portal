
import { useEffect, useState } from 'react'
import { useParams, useNavigate, useLocation } from 'react-router-dom'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { SuccessMessage } from '@/shared/components/SuccessMessage'
import { ErrorMessage } from '@/shared/components/ErrorMessage'

import {
  getUserById,
  changeEmail,
  enableUser,
  disableUser,
  softDeleteUser,
  hardDeleteUser,
  getRolesPage,
  changeRoles
} from '@/modules/auth/api/adminApi'
import type { UserDto, RoleDto } from '@/modules/auth/types/types'
import { useAuth } from '@/modules/auth/api/useAuth'
import { usePreservedBack } from '@/shared/hooks/usePreservedBack'
import { ConfirmDialog } from '@/shared/components/ConfirmDialog'

export function EditUserPage() {
  const { id } = useParams<{ id: string }>()
  const location = useLocation()
  const navigate = useNavigate()
  const goBack = usePreservedBack('/admin', 'admin:return')
  const { user: currentUser } = useAuth()
  
  const [userData, setUserData] = useState<UserDto | null>(null)
  const [newEmail, setNewEmail] = useState('')
  const [availableRoles, setAvailableRoles] = useState<RoleDto[]>([])
  const [selectedRoles, setSelectedRoles] = useState<string[]>([])
  const [confirmAction, setConfirmAction] = useState<null | 'disable' | 'softDelete' | 'hardDelete'>(null)
  
  const { 
    error, 
    success,
    isLoading, 
    errorCode,
    handleError, 
    handleSuccess, 
    clearError, 
    clearSuccess,
    startLoading, 
    stopLoading 
  } = useErrorHandler()

  const from = location.state?.from?.pathname || '/admin'
  const search = location.state?.from?.search || ''

  const userRoles = currentUser?.roles || []
  const isSuperAdmin = userRoles.includes('ROLE_SUPERADMIN')
  const isAdmin = isSuperAdmin || userRoles.includes('ROLE_ADMIN')

  useEffect(() => {
    if (!isAdmin || !id) {
      navigate('/')
      return
    }

    const loadUser = async () => {
      startLoading()
      clearError()
      clearSuccess()
      
      try {
        const data = await getUserById(id)
        setUserData(data)
        setNewEmail(data.email)
        setSelectedRoles(data.roles || [])
      } catch (err) {
        handleError(err)
      } finally {
        stopLoading()
      }
    }

    loadUser()
  }, [id, isAdmin, navigate])

  useEffect(() => {
    if (!isSuperAdmin) return
    const loadRoles = async () => {
      try {
        const rolesPage = await getRolesPage({ page: 0, size: 100 })
        setAvailableRoles(rolesPage.content || [])
      } catch (err) {
        handleError(err)
      }
    }
    loadRoles()
  }, [isSuperAdmin])

  if (!isAdmin) {
    return null
  }

  const handleBack = () => {
    goBack()
  }

  const handleChangeEmail = async (e: React.FormEvent) => {
    e.preventDefault()
    
    if (!id || !newEmail || newEmail === userData?.email) return
    
    startLoading()
    clearError()
    
    try {
      await changeEmail(id, newEmail)

      const updatedData = await getUserById(id)
      setUserData(updatedData)
      
      handleSuccess('Email успешно изменен. Пользователю отправлено письмо для подтверждения.')
      
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  const handleEnableUser = async () => {
    if (!id) return
    
    startLoading()
    clearError()
    
    try {
      await enableUser(id)
      const updatedData = await getUserById(id)
      setUserData(updatedData)
      handleSuccess('Пользователь успешно активирован')
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  const handleDisableUser = async () => {
    if (!id || !userData) return

    startLoading()
    clearError()
    
    try {
      await disableUser(id)
      const updatedData = await getUserById(id)
      setUserData(updatedData)
      handleSuccess('Пользователь успешно отключен')
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  const handleSoftDelete = async () => {
    if (!id || !userData) return

    startLoading()
    clearError()
    
    try {
      await softDeleteUser(id)
      const updatedData = await getUserById(id)
      setUserData(updatedData)
      handleSuccess('Пользователь успешно удален (мягкое удаление)')
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  const handleHardDelete = async () => {
    if (!id || !userData) return

    startLoading()
    clearError()
    
    try {
      await hardDeleteUser(id)
      handleBack() 
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  const handleRolesChange = async () => {
    if (!id || !isSuperAdmin) return
    startLoading()
    clearError()
    clearSuccess()
    try {
      await changeRoles({ target_id: id, roles: selectedRoles })
      const updatedData = await getUserById(id)
      setUserData(updatedData)
      handleSuccess('Роли пользователя обновлены')
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  if (isLoading && !userData) {
    return <div className="container mx-auto p-4">Загрузка данных пользователя...</div>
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
  return (
    <div className="container mx-auto p-4">
      
      {error && (
        <ErrorMessage 
          error={error}
          errorCode={errorCode}
          className="mb-4"
        />
      )}

      {success && (
        <SuccessMessage 
          message={success}
          className="mb-4"
          onClose={clearSuccess}
        />
      )}

      <div className="flex justify-between items-center mb-6">
        <h1 className="text-2xl font-bold">Управление пользователем</h1>
        <button
          onClick={handleBack}
          className="px-4 py-2 bg-gray-200 text-gray-700 rounded hover:bg-gray-300"
        >
          Назад в админ-панель
        </button>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        
        <div className="bg-white shadow rounded-lg p-6">
          <h2 className="text-lg font-semibold mb-4">Информация о пользователе</h2>
          <div className="space-y-3">
            <div>
              <label className="block text-sm font-medium text-gray-500">ID</label>
              <p className="mt-1 font-mono text-sm">{userData.id}</p>
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-500">Текущий Email</label>
              <p className="mt-1">{userData.email}</p>
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-500">Статус</label>
              <p className="mt-1">
                <span className={`px-2 py-1 rounded text-xs ${
                  userData.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                  userData.status === 'DISABLED' ? 'bg-red-100 text-red-800' :
                  userData.status === 'DELETED' ? 'bg-gray-100 text-gray-800' :
                  'bg-yellow-100 text-yellow-800'
                }`}>
                  {userData.status === 'ACTIVE' ? 'Активен' : 
                   userData.status === 'DISABLED' ? 'Отключен' : 
                   userData.status === 'DELETED' ? 'Удален' : 
                   userData.status}
                </span>
              </p>
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-500">Роли</label>
              <div className="mt-1 flex flex-wrap gap-1">
                {(userData.roles || []).map((role) => (
                  <span
                    key={role}
                    className="px-2 py-1 bg-blue-100 text-blue-800 rounded text-xs"
                  >
                    {role}
                  </span>
                ))}
              </div>
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-500">Дата создания</label>
              <p className="mt-1">
                {new Date(userData.created_at).toLocaleDateString('ru-RU')}
              </p>
            </div>
          </div>
        </div>

        <div className="space-y-6">
          
          <div className="bg-white shadow rounded-lg p-6">
            <h2 className="text-lg font-semibold mb-4">Изменение email</h2>
            <form onSubmit={handleChangeEmail} className="space-y-3">
              <div>
                <label htmlFor="newEmail" className="block text-sm font-medium text-gray-700 mb-1">
                  Новый email
                </label>
                <input
                  type="email"
                  id="newEmail"
                  value={newEmail}
                  onChange={(e) => setNewEmail(e.target.value)}
                  className="w-full border border-gray-300 rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
                  placeholder="Новый email"
                />
              </div>
              <button
                type="submit"
                disabled={isLoading || !newEmail || newEmail === userData.email}
                className="w-full px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600 disabled:opacity-50"
              >
                Изменить email
              </button>
            </form>
            <p className="mt-3 text-sm text-gray-500">
              После изменения email пользователю будет отправлено письмо для подтверждения.
            </p>
          </div>

          <div className="bg-white shadow rounded-lg p-6">
            <h2 className="text-lg font-semibold mb-4">Управление статусом</h2>
            <div className="space-y-3">
              {userData.status !== 'ACTIVE' && (
                <button
                  onClick={handleEnableUser}
                  disabled={isLoading}
                  className="w-full px-4 py-2 bg-green-500 text-white rounded hover:bg-green-600 disabled:opacity-50"
                >
                  Активировать пользователя
                </button>
              )}
              
              {userData.status === 'ACTIVE' && (
                <button
                  onClick={() => setConfirmAction('disable')}
                  disabled={isLoading}
                  className="w-full px-4 py-2 bg-yellow-500 text-white rounded hover:bg-yellow-600 disabled:opacity-50"
                >
                  Отключить пользователя
                </button>
              )}
            </div>
          </div>

          {isSuperAdmin && (
            <div className="bg-white shadow rounded-lg p-6">
              <h2 className="text-lg font-semibold mb-4">Управление ролями</h2>
              {availableRoles.length === 0 ? (
                <p className="text-sm text-gray-500">Список ролей пуст или не загружен.</p>
              ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  {availableRoles.map((role) => (
                    <label key={role.id} className="flex items-center gap-2 text-sm">
                      <input
                        type="checkbox"
                        checked={selectedRoles.includes(role.name)}
                        onChange={(e) => {
                          setSelectedRoles((prev) =>
                            e.target.checked
                              ? [...prev, role.name]
                              : prev.filter((r) => r !== role.name)
                          )
                        }}
                      />
                      <span>{role.name}</span>
                    </label>
                  ))}
                </div>
              )}
              <button
                onClick={handleRolesChange}
                disabled={isLoading}
                className="mt-4 w-full px-4 py-2 bg-indigo-500 text-white rounded hover:bg-indigo-600 disabled:opacity-50"
              >
                Сохранить роли
              </button>
            </div>
          )}

          {isSuperAdmin && (
            <div className="bg-white shadow rounded-lg p-6">
              <h2 className="text-lg font-semibold mb-4 text-red-600">Опасные действия</h2>
              <div className="space-y-3">
                {userData.status !== 'DELETED' && (
                  <button
                    onClick={() => setConfirmAction('softDelete')}
                    disabled={isLoading}
                    className="w-full px-4 py-2 bg-orange-500 text-white rounded hover:bg-orange-600 disabled:opacity-50"
                  >
                    Мягкое удаление
                  </button>
                )}
                
                <button
                  onClick={() => setConfirmAction('hardDelete')}
                  disabled={isLoading}
                  className="w-full px-4 py-2 bg-red-600 text-white rounded hover:bg-red-700 disabled:opacity-50"
                >
                  Полное удаление
                </button>
              </div>
              <p className="mt-3 text-sm text-gray-500">
                • Мягкое удаление: пользователь помечается как удаленный, но данные сохраняются<br/>
                • Полное удаление: все данные пользователя удаляются безвозвратно
              </p>
            </div>
          )}
        </div>
      </div>

      <div className="mt-6 bg-blue-50 border border-blue-200 rounded-lg p-4">
        <h3 className="text-sm font-medium text-blue-800 mb-2">Примечания:</h3>
        <ul className="text-sm text-blue-700 space-y-1">
          <li>• Изменение ролей доступно через API администрирования</li>
          <li>• Смена пароля доступна только самому пользователю через профиль</li>
          <li>• После изменения email пользователь должен подтвердить новый адрес</li>
          {!isSuperAdmin && (
            <li>• Полное удаление пользователей доступно только SUPERADMIN</li>
          )}
        </ul>
      </div>
      <ConfirmDialog
        open={confirmAction === 'disable'}
        title="Отключение пользователя"
        message={`Вы уверены, что хотите отключить пользователя ${userData.email}?`}
        confirmText="Отключить"
        cancelText="Отмена"
        danger
        onCancel={() => setConfirmAction(null)}
        onConfirm={() => {
          setConfirmAction(null)
          void handleDisableUser()
        }}
      />
      <ConfirmDialog
        open={confirmAction === 'softDelete'}
        title="Мягкое удаление"
        message={`Вы уверены, что хотите мягко удалить пользователя ${userData.email}?`}
        confirmText="Удалить"
        cancelText="Отмена"
        danger
        onCancel={() => setConfirmAction(null)}
        onConfirm={() => {
          setConfirmAction(null)
          void handleSoftDelete()
        }}
      />
      <ConfirmDialog
        open={confirmAction === 'hardDelete'}
        title="Полное удаление"
        message={`ВНИМАНИЕ: это действие навсегда удалит пользователя ${userData.email}. Продолжить?`}
        confirmText="Удалить навсегда"
        cancelText="Отмена"
        danger
        onCancel={() => setConfirmAction(null)}
        onConfirm={() => {
          setConfirmAction(null)
          void handleHardDelete()
        }}
      />
    </div>
  )
}
