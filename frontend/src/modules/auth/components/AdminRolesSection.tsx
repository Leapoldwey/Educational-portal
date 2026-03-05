import type { PageRoleDto, RoleDto } from '@/modules/auth/types/types'
import { Pagination } from '@/shared/components/Pagination'
import { PageSizeSelector } from '@/shared/components/PageSizeSelector'
import { PreservedLink } from '@/shared/components/PreservedLink'

type AdminRolesSectionProps = {
  rolesPage: PageRoleDto | null
  rolesPageNum: number
  rolesPageSize: number
  onPageChange: (page: number) => void
  onPageSizeChange: (size: number) => void
  onDeleteClick: (role: RoleDto) => void
}

export function AdminRolesSection({
  rolesPage,
  rolesPageNum,
  rolesPageSize,
  onPageChange,
  onPageSizeChange,
  onDeleteClick,
}: AdminRolesSectionProps) {
  return (
    <div className="bg-white shadow rounded-lg p-4 mb-6">
      <div className="flex justify-between items-center mb-4">
        <h2 className="text-xl font-semibold">Управление ролями</h2>
        <PreservedLink
          to="/admin/roles/create"
          className="px-4 py-2 bg-green-500 text-white rounded hover:bg-green-600"
        >
          Создать роль
        </PreservedLink>
      </div>
      <div className="flex justify-between items-center mb-4">
        <PageSizeSelector
          pageSize={rolesPageSize}
          onPageSizeChange={(size) => {
            onPageSizeChange(size)
            onPageChange(0)
          }}
        />
        <span className="text-sm text-gray-600">
          Показано {rolesPage?.content?.length || 0} из {rolesPage?.totalElements || 0} ролей
        </span>
      </div>
      {!rolesPage?.content || rolesPage.content.length === 0 ? (
        <div className="bg-gray-50 rounded-lg p-6 text-center text-gray-500">
          Роли пока не созданы
        </div>
      ) : (
        <>
          <div className="md:hidden space-y-3">
            {rolesPage?.content?.map((role) => (
              <div key={role.id} className="border rounded-lg p-3 bg-white">
                <div className="text-sm text-gray-500">ID</div>
                <div className="font-mono text-sm break-all">{role.id}</div>
                <div className="mt-2 text-sm text-gray-500">Название</div>
                <div className="font-medium">{role.name}</div>
                <div className="mt-3 flex flex-wrap gap-2">
                  <PreservedLink
                    to={`/admin/roles/${role.id}`}
                    className="px-3 py-1 bg-blue-100 text-blue-700 rounded text-sm hover:bg-blue-200"
                  >
                    Редактировать
                  </PreservedLink>
                  <button
                    onClick={() => onDeleteClick(role)}
                    className="px-3 py-1 bg-red-100 text-red-700 rounded text-sm hover:bg-red-200"
                  >
                    Удалить
                  </button>
                </div>
              </div>
            ))}
          </div>
          <div className="overflow-x-auto hidden md:block">
            <table className="min-w-full">
              <thead>
                <tr className="bg-gray-50">
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">ID</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Название</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Действия</th>
                </tr>
              </thead>
              <tbody>
                {rolesPage?.content?.map((role) => (
                  <tr key={role.id} className="border-t hover:bg-gray-50">
                    <td className="px-4 py-3 font-mono text-sm">{role.id}</td>
                    <td className="px-4 py-3 font-medium">{role.name}</td>
                    <td className="px-4 py-3">
                      <div className="flex space-x-2">
                        <PreservedLink
                          to={`/admin/roles/${role.id}`}
                          className="px-3 py-1 bg-blue-100 text-blue-700 rounded text-sm hover:bg-blue-200"
                        >
                          Редактировать
                        </PreservedLink>
                        <button
                          onClick={() => onDeleteClick(role)}
                          className="px-3 py-1 bg-red-100 text-red-700 rounded text-sm hover:bg-red-200"
                        >
                          Удалить
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {rolesPage && rolesPage.totalPages > 1 && (
            <div className="mt-4">
              <Pagination
                currentPage={rolesPageNum}
                totalPages={rolesPage.totalPages}
                onPageChange={onPageChange}
              />
            </div>
          )}
        </>
      )}
    </div>
  )
}
