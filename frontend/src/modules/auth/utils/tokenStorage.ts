const ACCESS_KEY = 'portal_access_token'
const REFRESH_KEY = 'portal_refresh_token'

export function getAccessToken(): string | null {
  const v = sessionStorage.getItem(ACCESS_KEY)
  if (v == null || v === '' || v === 'undefined') return null
  return v
}

export function getRefreshToken(): string | null {
  return sessionStorage.getItem(REFRESH_KEY)
}

export function setTokens(access: string | undefined, refresh?: string): void {
  if (access != null && access !== '' && access !== 'undefined') {
    sessionStorage.setItem(ACCESS_KEY, access)
  } else {
    sessionStorage.removeItem(ACCESS_KEY)
  }
  if (refresh) {
    sessionStorage.setItem(REFRESH_KEY, refresh)
  } else {
    sessionStorage.removeItem(REFRESH_KEY)
  }
}

export function clearTokens(): void {
  sessionStorage.removeItem(ACCESS_KEY)
  sessionStorage.removeItem(REFRESH_KEY)
}

export function hasStoredTokens(): boolean {
  return !!getAccessToken()
}
