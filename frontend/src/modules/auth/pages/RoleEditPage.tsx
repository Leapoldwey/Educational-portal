import { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { getRoleById, updateRole, deleteRole } from '@/modules/auth/api/adminApi'
import { useAuth } from '@/modules/auth/api/useAuth'
import { usePreservedBack } from '@/shared/hooks/usePreservedBack'
import type { RoleDto } from '@/modules/auth/types/types'
import { ConfirmDialog } from '@/shared/components/ConfirmDialog'

export function RoleEditPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const goBack = usePreservedBack('/admin', 'admin:return')
  const { user } = useAuth()

  const [role, setRole] = useState<RoleDto | null>(null)
  const [roleName, setRoleName] = useState('')
  const [isDeleteConfirmOpen, setIsDeleteConfirmOpen] = useState(false)
  const { error, isLoading, handleError, clearError, startLoading, stopLoading } = useErrorHandler()

  const isSuperAdmin = (user?.roles || []).includes('ROLE_SUPERADMIN')

  useEffect(() => {
    if (!isSuperAdmin) {
      navigate('/')
      return
    }
    if (!id) return
    const loadRole = async () => {
      startLoading()
      clearError()
      try {
        const data = await getRoleById(id)
        setRole(data)
        setRoleName(data.name)
      } catch (err) {
        handleError(err)
      } finally {
        stopLoading()
      }
    }
    loadRole()
  }, [id, isSuperAdmin])

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!id || !roleName) return
    startLoading()
    clearError()
    try {
      await updateRole(id, roleName)
      goBack()
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  const handleDelete = async () => {
    if (!id) return
    startLoading()
    clearError()
    try {
      await deleteRole(id)
      goBack()
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  if (!isSuperAdmin) return null

  return (
    <div className="container mx-auto p-4 max-w-md">
      <div className="flex justify-between items-center mb-6">
        <h1 className="text-2xl font-bold">Редактирование роли</h1>
        <button
          onClick={goBack}
          className="px-4 py-2 bg-gray-200 text-gray-700 rounded hover:bg-gray-300"
        >
          Назад
        </button>
      </div>

      {error && (
        <div className="mb-6 bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded">
          {error}
        </div>
      )}

      <form onSubmit={handleSave} className="bg-white shadow rounded-lg p-6 space-y-4">
        <div>
          <label htmlFor="roleName" className="block text-sm font-medium text-gray-700 mb-1">
            Название роли
          </label>
          <input
            id="roleName"
            type="text"
            value={roleName}
            onChange={(e) => setRoleName(e.target.value)}
            className="w-full border border-gray-300 rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
            required
          />
        </div>
        <button
          type="submit"
          disabled={isLoading || !roleName}
          className="w-full px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600 disabled:opacity-50"
        >
          {isLoading ? 'Сохранение...' : 'Сохранить'}
        </button>
      </form>

      {role && (
        <button
          onClick={() => setIsDeleteConfirmOpen(true)}
          disabled={isLoading}
          className="mt-4 w-full px-4 py-2 bg-red-600 text-white rounded hover:bg-red-700 disabled:opacity-50"
        >
          Удалить роль
        </button>
      )}
      <ConfirmDialog
        open={isDeleteConfirmOpen}
        title="Удаление роли"
        message="Вы уверены, что хотите удалить эту роль?"
        confirmText="Удалить"
        cancelText="Отмена"
        danger
        onCancel={() => setIsDeleteConfirmOpen(false)}
        onConfirm={() => {
          setIsDeleteConfirmOpen(false)
          void handleDelete()
        }}
      />
    </div>
  )
}
