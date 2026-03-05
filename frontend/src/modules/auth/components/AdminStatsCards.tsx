import type { PageUserDto, PageRoleDto } from '@/modules/auth/types/types'

type AdminStatsCardsProps = {
  usersPage: PageUserDto | null
  rolesPage: PageRoleDto | null
}

export function AdminStatsCards({ usersPage, rolesPage }: AdminStatsCardsProps) {
  return (
    <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
      <div className="bg-white shadow rounded-lg p-4">
        <h3 className="text-lg font-semibold mb-2">Всего пользователей</h3>
        <p className="text-2xl font-bold">{usersPage?.totalElements || 0}</p>
      </div>
      <div className="bg-white shadow rounded-lg p-4">
        <h3 className="text-lg font-semibold mb-2">Всего ролей</h3>
        <p className="text-2xl font-bold">{rolesPage?.totalElements || 0}</p>
      </div>
      <div className="bg-white shadow rounded-lg p-4">
        <h3 className="text-lg font-semibold mb-2">Активных пользователей</h3>
        <p className="text-2xl font-bold">
          {usersPage?.content?.filter(u => u.status === 'ACTIVE').length || 0}
        </p>
      </div>
    </div>
  )
}
