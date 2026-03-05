import { useState } from 'react'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import { useAuth } from '@/modules/auth/api/useAuth'
import { login } from '@/modules/auth/api/authApi'
import { setTokens } from '@/modules/auth/utils/tokenStorage'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { forgotPassword } from '@/modules/auth/api/authApi'
import { setActorType, type ActorType } from '@/shared/utils/actorType'

export function LoginPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [actorType, setActorTypeState] = useState<ActorType>('STUDENT')
  const [showForgotPassword, setShowForgotPassword] = useState(false)
  const [forgotEmail, setForgotEmail] = useState('')
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const { login: apiLogin, refreshUser } = useAuth()
  const { error, isLoading, handleError, clearError, startLoading, stopLoading } = useErrorHandler()
  const navigate = useNavigate()
  const location = useLocation()
  const loggedOutNow = sessionStorage.getItem('auth:logged-out') === '1'
  const routeFromState = location.state?.from?.pathname || '/'
  const from =
    loggedOutNow
      ? '/'
      : (routeFromState.startsWith('/chat/') ? '/chat' : routeFromState)

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    clearError()
    startLoading()

    try {
      setActorType(actorType)
      const tokens = await login({ email, password })

      if (!tokens.accessToken) {
        handleError(new Error('Ошибка: сервер не вернул токен'))
        return
      }

      setTokens(tokens.accessToken, tokens.refreshToken)
      await refreshUser()
      if (loggedOutNow) {
        sessionStorage.removeItem('auth:logged-out')
      }
      navigate(from, { replace: true })
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  async function handleForgotPasswordSubmit(e: React.FormEvent) {
    e.preventDefault()
    clearError()
    setSuccessMessage(null)
    startLoading()
    
    try {
      await forgotPassword(forgotEmail)
      setSuccessMessage(`Инструкции по восстановлению пароля отправлены на ${forgotEmail}`)
      setTimeout(() => {
        setSuccessMessage(null)
      }, 5000)
    } catch (err) {
      handleError(err)
    } finally {
      stopLoading()
    }
  }

  return (
    <div className="max-w-sm mx-auto py-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">
        {showForgotPassword ? 'Восстановление пароля' : 'Вход'}
      </h1>

      {error && (
        <div className="text-red-600 text-sm bg-red-50 p-3 rounded-md mb-4">{error}</div>
      )}

      {successMessage && (
        <div className="text-green-700 text-sm bg-green-50 p-3 rounded-md mb-4">
          {successMessage}
        </div>
      )}
      
      {showForgotPassword ? (
        
        <>
          <p className="text-gray-600 mb-4">
            Введите ваш email, и мы отправим вам инструкции по восстановлению пароля.
          </p>
          
          <form onSubmit={handleForgotPasswordSubmit} className="space-y-4">
            <div>
              <label htmlFor="forgotEmail" className="block text-sm font-medium text-gray-700 mb-1">
                Email
              </label>
              <input
                id="forgotEmail"
                type="email"
                value={forgotEmail}
                onChange={(e) => {
                  setForgotEmail(e.target.value)
                  clearError()
                  setSuccessMessage(null)
                }}
                required
                className="w-full border border-gray-300 rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500"
                placeholder="you@example.com"
              />
            </div>
            
            <div className="flex space-x-3">
              <button
                type="button"
                onClick={() => {
                  setShowForgotPassword(false)
                  clearError()
                  setSuccessMessage(null)
                }}
                className="flex-1 border border-gray-300 text-gray-700 py-2 rounded-md hover:bg-gray-50"
              >
                Назад
              </button>
              
              <button
                type="submit"
                disabled={isLoading}
                className="flex-1 bg-indigo-600 text-white py-2 rounded-md hover:bg-indigo-700 disabled:opacity-50"
              >
                {isLoading ? 'Отправка...' : 'Отправить'}
              </button>
            </div>
          </form>
        </>
      ) : (
        
        <>
          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                Роль для входа
              </label>
              <div className="flex gap-3">
                <label className="flex items-center gap-2 text-sm">
                  <input
                    type="radio"
                    name="actorType"
                    value="STUDENT"
                    checked={actorType === 'STUDENT'}
                    onChange={() => setActorTypeState('STUDENT')}
                  />
                  Студент
                </label>
                <label className="flex items-center gap-2 text-sm">
                  <input
                    type="radio"
                    name="actorType"
                    value="TUTOR"
                    checked={actorType === 'TUTOR'}
                    onChange={() => setActorTypeState('TUTOR')}
                  />
                  Преподаватель
                </label>
              </div>
            </div>
            <div>
              <label htmlFor="email" className="block text-sm font-medium text-gray-700 mb-1">
                Email
              </label>
              <input
                id="email"
                type="email"
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value)
                  clearError()
                  setSuccessMessage(null)
                }}
                required
                className="w-full border border-gray-300 rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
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
                  setSuccessMessage(null)
                }}
                required
                className="w-full border border-gray-300 rounded-md px-3 py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>
            
            <button
              type="submit"
              disabled={isLoading}
              className="w-full bg-indigo-600 text-white py-2 rounded-md hover:bg-indigo-700 disabled:opacity-50"
            >
              {isLoading ? 'Вход...' : 'Войти'}
            </button>
          </form>
          
          <div className="mt-4 space-y-3">
            <div className="text-center">
              <button
                type="button"
                onClick={() => setShowForgotPassword(true)}
                className="text-sm text-indigo-600 hover:text-indigo-500 hover:underline"
              >
                Забыли пароль?
              </button>
            </div>
            
            <p className="text-sm text-gray-600 text-center">
              Нет аккаунта?{' '}
              <Link to="/register" className="text-indigo-600 hover:underline">
                Зарегистрироваться
              </Link>
            </p>
          </div>
        </>
      )}
    </div>
  )
}