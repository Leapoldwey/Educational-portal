import { useAuth } from './useAuth'

export function useAdmin() {
  const { user } = useAuth()
  
  const isAdmin = user?.roles?.some(r => ['ROLE_ADMIN', 'ROLE_SUPERADMIN'].includes(r)) || false
  const isSuperAdmin = user?.roles?.includes('SUPERADMIN') || false
  
  return {
    isAdmin,
    isSuperAdmin,
    hasRole: (role: string) => user?.roles?.includes(role) || false,
    hasAnyRole: (roles: string[]) => 
      user?.roles?.some(r => roles.includes(r)) || false
  }
}