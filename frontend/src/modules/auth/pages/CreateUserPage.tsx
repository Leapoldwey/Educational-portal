
import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { createUser } from '@/modules/auth/api/adminApi'
import { useAuth } from '@/modules/auth/api/useAuth'
import { usePreservedBack } from '@/shared/hooks/usePreservedBack'

export function CreateUserPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const goBack = usePreservedBack('/admin', 'admin:return')
  const fromPath = location.state?.from?.pathname || '/admin'
  const fromSearch = location.state?.from?.search || ''

  const { user } = useAuth()
  
  const [formData, setFormData] = useState({
    email: '',
    password: '',
    confirmPassword: '',
  })
  
  const { 
    error, 
    isLoading, 
    handleError, 
    clearError, 
    startLoading, 
    stopLoading 
  } = useErrorHandler()

  const userRoles = user?.roles || []
  const isAdmin = userRoles.includes('ROLE_ADMIN') || userRoles.includes('ROLE_SUPERADMIN')

  if (!isAdmin) {
    navigate('/')
    return null
  }

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target
    setFormData(prev => ({
      ...prev,
      [name]: value
    }))
    clearError()
  }

  const validateForm = () => {
    if (!formData.email) {
      handleError(new Error('Email обязателен'))
      return false
    }
    
    if (!formData.password) {
      handleError(new Error('Пароль обязателен'))
      return false
    }
    
    if (formData.password !== formData.confirmPassword) {
      handleError(new Error('Пароли не совпадают'))
      return false
    }
    
    if (formData.password.length < 12) {
      handleError(new Error('Пароль должен содержать минимум 12 символов'))
      return false
    }
    
    return true
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    
    if (!validateForm()) {
      return
    }
    
    startLoading()
    clearError()
    
    try {
      await createUser(formData.email, formData.password)

      navigate(`${fromPath}${fromSearch}`, {
        state: {
          message: `Пользователь ${formData.email} успешно создан`,
          messageType: 'success'
        }
      })
      
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  return (
    <div className="container mx-auto p-4 max-w-md">
      <div className="flex justify-between items-center mb-6">
        <h1 className="text-2xl font-bold">Создание пользователя</h1>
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

      <form onSubmit={handleSubmit} className="bg-white shadow rounded-lg p-6">
        <div className="space-y-4">
          <div>
            <label htmlFor="email" className="block text-sm font-medium text-gray-700 mb-1">
              Email *
            </label>
            <input
              type="email"
              id="email"
              name="email"
              value={formData.email}
              onChange={handleChange}
              required
              className="w-full border border-gray-300 rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
              placeholder="user@example.com"
            />
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-medium text-gray-700 mb-1">
              Пароль *
            </label>
            <input
              type="password"
              id="password"
              name="password"
              value={formData.password}
              onChange={handleChange}
              required
              className="w-full border border-gray-300 rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
              placeholder="Минимум 12 символов"
            />
          </div>

          <div>
            <label htmlFor="confirmPassword" className="block text-sm font-medium text-gray-700 mb-1">
              Подтвердите пароль *
            </label>
            <input
              type="password"
              id="confirmPassword"
              name="confirmPassword"
              value={formData.confirmPassword}
              onChange={handleChange}
              required
              className="w-full border border-gray-300 rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
          </div>
        </div>

        <div className="mt-8 pt-6 border-t border-gray-200 flex space-x-3">
          <button
            type="submit"
            disabled={isLoading}
            className="flex-1 px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600 disabled:opacity-50"
          >
            {isLoading ? 'Создание...' : 'Создать пользователя'}
          </button>
          <button
            type="button"
            onClick={goBack}
            disabled={isLoading}
            className="px-4 py-2 border border-gray-300 text-gray-700 rounded hover:bg-gray-50 disabled:opacity-50"
          >
            Отмена
          </button>
        </div>
      </form>

      <div className="mt-6 text-sm text-gray-500">
        <p>* - обязательные поля</p>
      </div>
    </div>
  )
}