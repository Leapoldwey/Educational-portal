import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { register } from '@/modules/auth/api/authApi'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { ErrorMessage } from '@/shared/components/ErrorMessage'

export function RegisterPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [isSuccess, setIsSuccess] = useState(false)
  const navigate = useNavigate()

  const { 
    error, 
    errorCode, 
    fieldErrors, 
    isLoading, 
    handleError, 
    clearError,
    startLoading,
    stopLoading 
  } = useErrorHandler()
  
  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    clearError()
    startLoading()
    
    try {
      const userData = await register({ email, password })
      setIsSuccess(true)
      
      setEmail('')
      setPassword('')
      
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  return (
    <div className="max-w-sm mx-auto py-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Регистрация</h1>
      
      <ErrorMessage error={error} errorCode={errorCode} className="mb-4" />

      {fieldErrors.email && (
        <div className="text-red-600 text-sm mb-2">{fieldErrors.email}</div>
      )}

      {isSuccess ? (
        <div className="success-message bg-green-50 p-6 rounded-md border border-green-200">
          <h3 className="text-lg font-semibold text-green-800 mb-3">Регистрация успешна!</h3>
          <p className="text-green-700 mb-2">
            Спасибо за регистрацию. На вашу почту <span className="font-medium">{email}</span> 
            было отправлено письмо с подтверждением.
          </p>
          <p className="text-green-700 mb-4">
            Пожалуйста, проверьте вашу почту и перейдите по ссылке 
            для активации аккаунта.
          </p>
          <button 
            onClick={() => navigate('/login')}
            className="w-full bg-green-600 text-white py-2 rounded-md hover:bg-green-700 transition-colors"
          >
            Перейти к входу
          </button>
        </div>
      ) : (
        
        <form onSubmit={handleSubmit} className="space-y-4">
          {error && (
            <div className="text-red-600 text-sm bg-red-50 p-3 rounded-md">{error}</div>
          )}
          <div>
            <label htmlFor="email" className="block text-sm font-medium text-gray-700 mb-1">
              Почта
            </label>
            <input
              id="email"
              type="email"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value)
                clearError()
              }}
              required
              className={`w-full border ${fieldErrors.email ? 'border-red-300' : 'border-gray-300'} rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500`}
            />
            {fieldErrors.email && (
              <div className="text-red-600 text-sm mt-1">{fieldErrors.email}</div>
            )}
          </div>
          <div>
            <label htmlFor="password" className="block text-sm font-medium text-gray-700 mb-1">
              Пароль
            </label>
            <input
              id="password"
              type="password"
              value={password}
              onChange={(e) => {
                setPassword(e.target.value)
                clearError()
              }}
              required
              className={`w-full border ${fieldErrors.password ? 'border-red-300' : 'border-gray-300'} rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500`}
            />
            {fieldErrors.password && (
              <div className="text-red-600 text-sm mt-1">{fieldErrors.password}</div>
            )}
          </div>
          <button
            type="submit"
            disabled={loading}
            className="w-full bg-indigo-600 text-white py-2 rounded-md hover:bg-indigo-700 disabled:opacity-50 transition-colors"
          >
            {isLoading ? 'Регистрация...' : 'Зарегистрироваться'}
          </button>
        </form>
      )}
      
      {!isSuccess && (
        <p className="mt-4 text-sm text-gray-600">
          Уже есть аккаунт? <Link to="/login" className="text-indigo-600 hover:underline">Войти</Link>
        </p>
      )}
    </div>
  )
}