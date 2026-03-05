import { Navigate } from 'react-router-dom'
import { useAuth } from '@/modules/auth/api/useAuth'

interface AdminRouteProps {
  children: React.ReactNode
  requireSuperAdmin?: boolean
}

export function AdminRoute({ children, requireSuperAdmin = false }: AdminRouteProps) {
  const { user, isLoading } = useAuth()
  
  if (isLoading) {
    return <div>Loading...</div>
  }
  
  if (!user) {
    return <Navigate to="/login" replace />
  }
  
   const userRoles = user.roles || []

  const isAdmin = user.roles?.some(r => ['ROLE_ADMIN', 'ROLE_SUPERADMIN'].includes(r))
  const isSuperAdmin = userRoles?.includes('ROLE_SUPERADMIN')
  
  if (!isAdmin || (requireSuperAdmin && !isSuperAdmin)) {
    return <Navigate to="/" replace />
  }
  
  return <>{children}</>
}