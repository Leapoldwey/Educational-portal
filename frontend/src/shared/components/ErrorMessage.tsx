import React from 'react'
import { hasErrorTranslation } from '../utils/errorMessages'

interface ErrorMessageProps {
  error: string | null
  errorCode?: string | null
  className?: string
  showCode?: boolean
}

export const ErrorMessage: React.FC<ErrorMessageProps> = ({
  error,
  errorCode,
  className = '',
  showCode = false,
}) => {
  if (!error) return null
  
  const isTranslated = errorCode ? hasErrorTranslation(errorCode) : false
  
  return (
    <div className={`bg-red-50 border-l-4 border-red-400 p-4 ${className}`}>
      <div className="flex">
        <div className="flex-shrink-0">
          <svg className="h-5 w-5 text-red-400" viewBox="0 0 20 20" fill="currentColor">
            <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zM8.707 7.293a1 1 0 00-1.414 1.414L8.586 10l-1.293 1.293a1 1 0 101.414 1.414L10 11.414l1.293 1.293a1 1 0 001.414-1.414L11.414 10l1.293-1.293a1 1 0 00-1.414-1.414L10 8.586 8.707 7.293z" clipRule="evenodd" />
          </svg>
        </div>
        <div className="ml-3">
          <p className="text-sm text-red-700">
            {error}
            {showCode && errorCode && (
              <span className="ml-2 text-xs text-red-500 opacity-75">
                [Код: {errorCode}{!isTranslated && ' (нет перевода)'}]
              </span>
            )}
          </p>
        </div>
      </div>
    </div>
  )
}