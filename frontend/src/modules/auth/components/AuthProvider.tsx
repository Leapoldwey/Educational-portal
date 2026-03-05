import {
  createContext,
  useCallback,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { getCurrentUser } from '@/modules/auth/api/authApi'
import { setTokens, clearTokens, hasStoredTokens } from '@/modules/auth/utils/tokenStorage'
import type { User } from '@/modules/auth/types/types'

interface AuthContextValue {
  user: User | null
  isAuthenticated: boolean
  isLoading: boolean
  login: (accessToken: string, refreshToken?: string) => void
  logout: () => void
  setUser: (user: User | null) => void
  refreshUser: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [user, setUser] = useState<User | null>(null)
  const [isLoading, setIsLoading] = useState(true)

  const logout = useCallback(() => {
    clearTokens()
    sessionStorage.setItem('auth:logged-out', '1')
    Object.keys(sessionStorage)
      .filter((key) => key.endsWith(':return') || key.startsWith('admin:return') || key.startsWith('chat:return'))
      .forEach((key) => sessionStorage.removeItem(key))
    queryClient.clear()
    setUser(null)
  }, [queryClient])

  const login = useCallback((accessToken: string, refreshToken?: string) => {
    setTokens(accessToken, refreshToken)
  }, [])

  const refreshUser = useCallback(async () => {
    const u = await getCurrentUser()
    setUser(u ?? null)
  }, [])

  useEffect(() => {
    if (!hasStoredTokens()) {
      setIsLoading(false)
      return
    }
    getCurrentUser()
      .then((u) => setUser(u ?? null))
      .catch(() => setUser(null))
      .finally(() => setIsLoading(false))
  }, [])

  useEffect(() => {
    const handleLogout = () => logout()
    window.addEventListener('auth:logout', handleLogout)
    return () => window.removeEventListener('auth:logout', handleLogout)
  }, [logout])

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: !!user,
      isLoading,
      login,
      logout,
      setUser,
      refreshUser,
    }),
    [user, isLoading, login, logout, refreshUser]
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export { AuthContext }
