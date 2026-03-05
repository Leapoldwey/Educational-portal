import { authClient } from '@/shared/api/clients'
import type { LoginRequest, RegisterRequest, TokenResponse, TokenResponseBackend, User, UserDto } from '@/modules/auth/types/types'
import { clearTokens } from '../utils/tokenStorage'

const AUTH_PREFIX = '/api/v1/auth'
const USERS_PREFIX = '/api/v1/users'

export async function login(credentials: LoginRequest): Promise<TokenResponse> {
  const { data } = await authClient.post<TokenResponseBackend>(
    `${AUTH_PREFIX}/login`, 
    credentials)

  const accessToken = data.access_token as string
 
  if (!accessToken || accessToken === '') {
    throw new Error('Invalid login response: no access_token')
  }

  return {
    accessToken,
    refreshToken: undefined,
    expiresIn: data.expires_in ? parseInt(String(data.expires_in), 10) : undefined,
  }
}

export async function forgotPassword(email: string): Promise<void> {
  await authClient.post(`${USERS_PREFIX}/forgot-password`, { email })
}

export async function register(payload: RegisterRequest): Promise<UserDto> {
  const { data } = await authClient.post<UserDto>(
    `${AUTH_PREFIX}/register`, 
    payload
  )
  
  if (!data.id || !data.email) {
    throw new Error('Неверный ответ при регистрации')
  }
  
  return data
}

export async function refreshAuth(): Promise<TokenResponse> {
  try {
    const { data } = await authClient.post<TokenResponseBackend | Record<string, unknown>>(
      `${AUTH_PREFIX}/refresh`, {}
    )
  
    const raw = data != null && typeof data === 'object' ? data : {}

    const accessToken = (raw as TokenResponseBackend).access_token ?? (raw as Record<string, unknown>).access_token

    if (typeof accessToken !== 'string' || accessToken === '') {
      throw new Error('Refresh failed: no access_token in response')
    }

    return {
      accessToken,
      refreshToken: undefined,
    }
  } catch (error: any) {
    console.error('Ошибка обновления токена:', error)
    throw error
  }
}

export async function getCurrentUser(): Promise<User | null> {
  try {
    const { data } = await authClient.get<UserDto>(`${AUTH_PREFIX}/me`)
    
    if (data) {
      return {
        id: data.id,
        email: data.email || '',
        roles: data.roles || [],
        created_at: data.created_at,
        last_login: data.last_login,
      }
    }
    
    return null
  } catch (error) {
    console.error('Ошибка получения пользователя:', error)
    return null
  }
}

export async function logout(): Promise<void> {
  try {
    await authClient.post(`${AUTH_PREFIX}/logout`, {})
  } catch (error) {
    console.error('Ошибка выхода:', error)
  } finally {
    clearTokens()
  }
}