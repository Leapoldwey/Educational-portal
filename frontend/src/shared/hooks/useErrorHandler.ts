import { useState, useCallback, useRef } from 'react'

interface ApiError extends Error {
  status?: number
  errorCode?: string
  originalError?: any
  responseData?: any
}

interface UseErrorHandlerReturn {
  error: string | null
  errorCode: string | null
  fieldErrors: Record<string, string>
  isLoading: boolean
  handleError: (err: unknown) => void
  clearError: () => void
  setError: (message: string) => void
  clearFieldError: (fieldName: string) => void
  withErrorHandling: <T>(promise: Promise<T>) => Promise<T>
  startLoading: () => void
  stopLoading: () => void
  success: string | null
  handleSuccess: (message: string) => void
  clearSuccess: () => void
}

export function useErrorHandler(): UseErrorHandlerReturn {
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)
  const [errorCode, setErrorCode] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [isLoading, setIsLoading] = useState(false)
  const errorRef = useRef<string | null>(null)
  const successRef = useRef<string | null>(null)

  const handleError = useCallback((err: unknown) => {
    console.error('Error occurred:', err)

    setError(null)
    setSuccess(null)
    setErrorCode(null)
    setFieldErrors({})

    if (err instanceof Error && err.name === 'ApiError') {
      const apiError = err as ApiError

      if (err.message === errorRef.current) {
        return
      }
      
      errorRef.current = err.message
      setError(err.message)
      setErrorCode(apiError.errorCode || null)

      if (apiError.responseData?.errors) {
        const newFieldErrors: Record<string, string> = {}
        apiError.responseData.errors.forEach((validationError: any) => {
          newFieldErrors[validationError.field] = validationError.message
        })
        setFieldErrors(newFieldErrors)
      }

      setTimeout(() => {
        if (errorRef.current === err.message) {
          setError(null)
          setErrorCode(null)
          errorRef.current = null
        }
      }, 5000)
      
      return
    }

    if (err instanceof Error) {
      setError(err.message)
      return
    }

    setError('Произошла неизвестная ошибка')
  }, [])

    const handleSuccess = useCallback((message: string) => {
    
    setError(null)
    setSuccess(null)

    if (message === successRef.current) {
      return
    }
    
    successRef.current = message
    setSuccess(message)

    setTimeout(() => {
      if (successRef.current === message) {
        setSuccess(null)
        successRef.current = null
      }
    }, 5000)
  }, [])

  const clearError = useCallback(() => {
    setError(null)
    setErrorCode(null)
    setFieldErrors({})
    errorRef.current = null
  }, [])

  const clearSuccess = useCallback(() => {
    setSuccess(null)
    successRef.current = null
  }, [])

  const clearFieldError = useCallback((fieldName: string) => {
    setFieldErrors(prev => {
      const newErrors = { ...prev }
      delete newErrors[fieldName]
      return newErrors
    })
  }, [])

  const withErrorHandling = useCallback(async <T,>(promise: Promise<T>): Promise<T> => {
    try {
      return await promise
    } catch (err) {
      handleError(err)
      throw err
    }
  }, [handleError])

  const startLoading = useCallback(() => setIsLoading(true), [])
  const stopLoading = useCallback(() => setIsLoading(false), [])

  return {
    error,
    errorCode,
    fieldErrors,
    isLoading,
    handleError,
    clearError,
    setError,
    clearFieldError,
    withErrorHandling,
    startLoading,
    stopLoading,
    success,
    handleSuccess,
    clearSuccess
  }
}

export function extractErrorCodeFromMessage(message: string): string | null {
  const knownCodes = [
    'EMAIL_ALREADY_EXIST', 'USER_NOT_FOUND', 'TUTOR_NOT_FOUND', 
    
  ]
  
  for (const code of knownCodes) {
    if (message.includes(code)) {
      return code
    }
  }
  
  return null
}