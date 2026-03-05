import type { PageUserDto } from '@/modules/auth/types/types'
import { Pagination } from '@/shared/components/Pagination'
import { PageSizeSelector } from '@/shared/components/PageSizeSelector'
import { PreservedLink } from '@/shared/components/PreservedLink'
import { formatDateTime } from '@/shared/utils/formatters'

type AdminUsersSectionProps = {
  usersPage: PageUserDto | null
  usersPageNum: number
  usersPageSize: number
  emailSearch: string
  onEmailSearchChange: (value: string) => void
  onUserSearch: () => void
  onSearchReset: () => void
  onPageChange: (page: number) => void
  onPageSizeChange: (size: number) => void
}

export function AdminUsersSection({
  usersPage,
  usersPageNum,
  usersPageSize,
  emailSearch,
  onEmailSearchChange,
  onUserSearch,
  onSearchReset,
  onPageChange,
  onPageSizeChange,
}: AdminUsersSectionProps) {
  return (
    <div className="bg-white shadow rounded-lg p-4 mb-6">
      <div className="flex flex-col md:flex-row md:justify-between md:items-center gap-3 mb-4">
        <h2 className="text-xl font-semibold">Управление пользователями</h2>
        <PreservedLink
          to="/admin/users/create"
          className="px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600"
        >
          Создать пользователя
        </PreservedLink>
      </div>
      <div className="mb-4 flex flex-col md:flex-row gap-2">
        <input
          type="email"
          value={emailSearch}
          onChange={(e) => onEmailSearchChange(e.target.value)}
          placeholder="Поиск пользователя по email"
          className="w-full md:max-w-md px-3 py-2 border border-gray-300 rounded-lg"
        />
        <button
          onClick={onUserSearch}
          className="px-4 py-2 bg-gray-900 text-white rounded-lg hover:bg-black"
        >
          Найти
        </button>
        <button
          onClick={onSearchReset}
          className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
        >
          Сброс
        </button>
      </div>
      <div className="flex justify-between items-center mb-4">
        <PageSizeSelector
          pageSize={usersPageSize}
          onPageSizeChange={(size) => {
            onPageSizeChange(size)
            onPageChange(0)
          }}
        />
        <span className="text-sm text-gray-600">
          Показано {usersPage?.content?.length || 0} из {usersPage?.totalElements || 0} пользователей
        </span>
      </div>
      <div className="md:hidden space-y-3">
        {usersPage?.content?.map((userItem) => (
          <div key={userItem.id} className="border rounded-lg p-3 bg-white">
            <div className="text-sm text-gray-500">Email</div>
            <div className="font-medium">{userItem.email}</div>
            <div className="mt-2 text-sm text-gray-500">Статус</div>
            <div className="mt-1">
              <span className={`px-2 py-1 rounded text-xs ${userItem.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                userItem.status === 'DISABLED' ? 'bg-red-100 text-red-800' :
                  'bg-gray-100 text-gray-800'
                }`}>
                {userItem.status === 'ACTIVE' ? 'Активен' :
                  userItem.status === 'DISABLED' ? 'Отключен' :
                    userItem.status}
              </span>
            </div>
            <div className="mt-2 text-sm text-gray-500">Роли</div>
            <div className="mt-1 flex flex-wrap gap-1">
              {(userItem.roles || []).map((role) => (
                <span key={role} className="px-2 py-1 bg-blue-100 text-blue-800 rounded text-xs">
                  {role}
                </span>
              ))}
            </div>
            <div className="mt-3 flex flex-wrap gap-2">
              <PreservedLink
                to={`/admin/users/${userItem.id}`}
                className="px-3 py-1 bg-gray-100 text-gray-700 rounded text-sm hover:bg-gray-200"
              >
                Просмотр
              </PreservedLink>
              <PreservedLink
                to={`/admin/users/${userItem.id}/edit`}
                className="px-3 py-1 bg-blue-100 text-blue-700 rounded text-sm hover:bg-blue-200"
              >
                Редактировать
              </PreservedLink>
            </div>
          </div>
        ))}
      </div>
      <div className="overflow-x-auto hidden md:block">
        <table className="min-w-full">
          <thead>
            <tr className="bg-gray-50">
              <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Email</th>
              <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Статус</th>
              <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Роли</th>
              <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Дата создания</th>
              <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Действия</th>
            </tr>
          </thead>
          <tbody>
            {usersPage?.content?.map((userItem) => (
              <tr key={userItem.id} className="border-t hover:bg-gray-50">
                <td className="px-4 py-3">{userItem.email}</td>
                <td className="px-4 py-3">
                  <span className={`px-2 py-1 rounded text-xs ${userItem.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                    userItem.status === 'DISABLED' ? 'bg-red-100 text-red-800' :
                      'bg-gray-100 text-gray-800'
                    }`}>
                    {userItem.status === 'ACTIVE' ? 'Активен' :
                      userItem.status === 'DISABLED' ? 'Отключен' :
                        userItem.status}
                  </span>
                </td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-1">
                    {(userItem.roles || []).map((role) => (
                      <span
                        key={role}
                        className="px-2 py-1 bg-blue-100 text-blue-800 rounded text-xs"
                      >
                        {role}
                      </span>
                    ))}
                  </div>
                </td>
                <td className="px-4 py-3 text-sm">
                  {formatDateTime(userItem.created_at)}
                </td>
                <td className="px-4 py-3">
                  <div className="flex space-x-2">
                    <PreservedLink
                      to={`/admin/users/${userItem.id}`}
                      className="px-3 py-1 bg-gray-100 text-gray-700 rounded text-sm hover:bg-gray-200"
                    >
                      Просмотр
                    </PreservedLink>
                    <PreservedLink
                      to={`/admin/users/${userItem.id}/edit`}
                      className="px-3 py-1 bg-blue-100 text-blue-700 rounded text-sm hover:bg-blue-200"
                    >
                      Редактировать
                    </PreservedLink>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {usersPage && usersPage.totalPages > 1 && (
        <div className="mt-4">
          <Pagination
            currentPage={usersPageNum}
            totalPages={usersPage.totalPages}
            onPageChange={onPageChange}
          />
        </div>
      )}
    </div>
  )
}
