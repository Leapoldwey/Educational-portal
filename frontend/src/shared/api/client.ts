import axios, { AxiosInstance, type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { getAccessToken, setTokens, clearTokens } from '@/modules/auth/utils/tokenStorage'
import { getActorType } from '@/shared/utils/actorType'
import { refreshAuth } from '@/modules/auth/api/authApi'
import { apiConfig } from './config'
import { getErrorMessage, ERROR_MESSAGES } from '@/shared/utils/errorMessages'

const handleApiError = (error: AxiosError): Promise<never> => {
  if (!error.response) {
    const networkError = new Error(
      error.code === 'ECONNABORTED' 
        ? 'Превышено время ожидания ответа от сервера'
        : 'Проблемы с подключением к серверу'
    )
    return Promise.reject(networkError)
  }
  
  const { status, data } = error.response
  
  let errorCode: string | undefined
  let errorMessage: string | undefined
  
  if (typeof data === 'object' && data !== null) {
    const responseData = data as Record<string, any>
    
    errorCode = responseData.errorCode
    
    if (!errorCode && responseData.code) {
      errorCode = responseData.code
    }
    
    errorMessage = responseData.message || responseData.error || responseData.detail
    
    if (!errorCode && errorMessage) {
      for (const knownCode of Object.keys(ERROR_MESSAGES)) {
        if (errorMessage.toUpperCase().includes(knownCode) || 
            errorMessage.includes(knownCode.toLowerCase())) {
          errorCode = knownCode
          break
        }
      }
      
      if (!errorCode) {
        if (errorMessage.toLowerCase().includes('email') && 
            errorMessage.toLowerCase().includes('already exist')) {
          errorCode = 'EMAIL_ALREADY_EXIST'
        } else if (errorMessage.toLowerCase().includes('user not found')) {
          errorCode = 'USER_NOT_FOUND'
        } else if (errorMessage.toLowerCase().includes('role already exist')) {
          errorCode = 'ROLE_ALREADY_EXIST'
        }
      }
    }
  }
  
  let userMessage: string
  
  if (errorCode) {
    userMessage = getErrorMessage(errorCode)
  } else {
    switch (status) {
      case 400:
        userMessage = 'Некорректный запрос'
        break
      case 401:
        userMessage = 'Требуется авторизация'
        break
      case 403:
        userMessage = 'Доступ запрещен'
        break
      case 404:
        userMessage = 'Ресурс не найден'
        break
      case 409:
        userMessage = 'Конфликт данных'
        break
      case 422:
        userMessage = 'Ошибка валидации'
        break
      case 429:
        userMessage = 'Слишком много запросов'
        break
      case 500:
        userMessage = 'Ошибка сервера'
        break
      case 502:
        userMessage = 'Проблемы с соединением'
        break
      case 503:
        userMessage = 'Сервис временно недоступен'
        break
      default:
        userMessage = `Ошибка ${status}`
    }
  }
  
  const enhancedError = new Error(userMessage)
  ;(enhancedError as any).name = 'ApiError'
  ;(enhancedError as any).status = status
  ;(enhancedError as any).errorCode = errorCode
  ;(enhancedError as any).originalError = error
  ;(enhancedError as any).responseData = data
  
  if (import.meta.env.DEV) {
    console.group('API Error')
    console.error('Message:', userMessage)
    console.error('Status:', status)
    console.error('Error Code:', errorCode)
    console.error('Original Error:', error)
    console.groupEnd()
  }
  
  return Promise.reject(enhancedError)
}

export function createApiClient(baseURL: string): AxiosInstance {
  const client = axios.create({
    baseURL,
    headers: {
      'Content-Type': 'application/json',
    },
    withCredentials: true,
    timeout: 10000,
  })

  client.interceptors.request.use((config: InternalAxiosRequestConfig) => {
    if (typeof FormData !== 'undefined' && config.data instanceof FormData) {
      delete config.headers['Content-Type']
    }
    const token = getAccessToken()
    if (token != null && token !== '') {
      config.headers.Authorization = `Bearer ${token}`
    }
    const actorType = getActorType()
    if (actorType && !config.headers['X-Actor-Type']) {
      config.headers['X-Actor-Type'] = actorType
    }
    return config
  },
   (error) => Promise.reject(error)
)

  let refreshPromise: Promise<string> | null = null

  client.interceptors.response.use(
    (response) => response,
    async (error) => {
      const originalRequest = error.config
    
      if (error.response?.status === 401 && !originalRequest._retry && !originalRequest.url?.includes('/auth/refresh')) {
        originalRequest._retry = true

      try {
          if (!refreshPromise) {
            refreshPromise = refreshAuth().then(tokens => {
              setTokens(tokens.accessToken, tokens.refreshToken)
              return tokens.accessToken
            }).finally(() => {
              refreshPromise = null
            })
          }
          
          const newAccessToken = await refreshPromise
          
          originalRequest.headers.Authorization = `Bearer ${newAccessToken}`
          
          return client(originalRequest)
        } catch (refreshError) {
          console.error('Token refresh failed:', refreshError)
          clearTokens()
          window.dispatchEvent(new CustomEvent('auth:logout'))
          return handleApiError(error)
        }
      }

      return handleApiError(error)
    }
  )

  return client
}

export const authClient = createApiClient(apiConfig.auth)
export const tutorClient = createApiClient(apiConfig.tutor)
export const studentClient = createApiClient(apiConfig.student)
export const scheduleClient = createApiClient(apiConfig.schedule)
export const chatClient = createApiClient(apiConfig.chat)
export const reviewClient = createApiClient(apiConfig.review)
export const materialClient = createApiClient(apiConfig.material)
export const notificationClient = createApiClient(apiConfig.notification)