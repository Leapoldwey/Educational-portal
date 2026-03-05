import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { createRole } from '@/modules/auth/api/adminApi'
import { useAuth } from '@/modules/auth/api/useAuth'
import { usePreservedBack } from '@/shared/hooks/usePreservedBack'

export function RoleCreatePage() {
  const navigate = useNavigate()
  const goBack = usePreservedBack('/admin', 'admin:return')
  const { user } = useAuth()

  const [roleName, setRoleName] = useState('')
  const { error, isLoading, handleError, clearError, startLoading, stopLoading } = useErrorHandler()

  const userRoles = user?.roles || []
  const isSuperAdmin = userRoles.includes('ROLE_SUPERADMIN')

  if (!isSuperAdmin) {
    navigate('/')
    return null
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!roleName) return
    startLoading()
    clearError()
    try {
      await createRole(roleName)
      goBack()
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  return (
    <div className="container mx-auto p-4 max-w-md">
      <div className="flex justify-between items-center mb-6">
        <h1 className="text-2xl font-bold">Создание роли</h1>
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

      <form onSubmit={handleSubmit} className="bg-white shadow rounded-lg p-6 space-y-4">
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
            placeholder="ROLE_EXAMPLE"
            required
          />
        </div>
        <button
          type="submit"
          disabled={isLoading || !roleName}
          className="w-full px-4 py-2 bg-green-500 text-white rounded hover:bg-green-600 disabled:opacity-50"
        >
          {isLoading ? 'Создание...' : 'Создать роль'}
        </button>
      </form>
    </div>
  )
}
