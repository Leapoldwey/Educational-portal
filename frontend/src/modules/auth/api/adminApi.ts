import { authClient } from '@/shared/api/clients'
import type {
  UserDto,
  PageUserDto,
  RoleDto,
  PageRoleDto,
  CreatingRole,
  UpdatingRole,
  GrantRoleRequest,
  RevokeRoleRequest,
  ChangeRolesRequest,
  TransferSuperAdmin,
  Pageable
} from '@/modules/auth/types/types'

const ADMIN_PREFIX = '/api/v1/admin'
const USERS_PREFIX = '/api/v1/users'
const ROLES_PREFIX = '/api/v1/roles'

export async function getUsersPage(
  pageable: Pageable = { page: 0, size: 20 }
): Promise<PageUserDto> {
  const params = new URLSearchParams({
    page: pageable.page.toString(),
    size: pageable.size.toString(),
    ...(pageable.sort && { sort: pageable.sort.join(',') })
  })
  
  const { data } = await authClient.get<PageUserDto>(`${USERS_PREFIX}?${params}`)
  return data
}

export async function searchUsersByEmail(
  email: string,
  pageable: Pageable = { page: 0, size: 20 },
): Promise<PageUserDto> {
  const params = new URLSearchParams({
    email,
    page: pageable.page.toString(),
    size: pageable.size.toString(),
    ...(pageable.sort && { sort: pageable.sort.join(',') }),
  })
  const { data } = await authClient.get<PageUserDto>(`${USERS_PREFIX}/search?${params}`)
  return data
}

export async function getUserById(id: string): Promise<UserDto> {
  const { data } = await authClient.get<UserDto>(`${USERS_PREFIX}/${id}`)
  return data
}

export async function updateUser(id: string, userData: Partial<UserDto>): Promise<UserDto> {
  const { data } = await authClient.put<UserDto>(`${USERS_PREFIX}/${id}`, userData)
  return data
}

export async function getUserEmail(id: string): Promise<{ id: string; email: string }> {
  const { data } = await authClient.get<{ id: string; email: string }>(`${USERS_PREFIX}/email/${id}`)
  return data
}

export async function createUser(email: string, password: string): Promise<any> {
  const response = await authClient.post(`${USERS_PREFIX}`, { email, password })
  return response.data
}

export async function changePassword(userId: string, oldPassword: string, newPassword: string): Promise<void> {
  await authClient.post(`${USERS_PREFIX}/${userId}/change-password`, {
    old_password: oldPassword,
    new_password: newPassword
  })
}

export async function changeEmail(userId: string, newEmail: string): Promise<void> {
  await authClient.post(`${USERS_PREFIX}/${userId}/change-email`, {
    new_email: newEmail
  })
}

export async function forgotPassword(email: string): Promise<void> {
  await authClient.post(`${USERS_PREFIX}/forgot-password`, { email })
}

export async function getRolesPage(
  pageable: Pageable = { page: 0, size: 20 }
): Promise<PageRoleDto> {
  const params = new URLSearchParams({
    page: pageable.page.toString(),
    size: pageable.size.toString(),
    ...(pageable.sort && { sort: pageable.sort.join(',') })
  })
  const { data } = await authClient.get<PageRoleDto>(`${ROLES_PREFIX}?${params}`)
  return data

}

export async function getRoleById(roleId: string): Promise<RoleDto> {
  const { data } = await authClient.get<RoleDto>(`${ROLES_PREFIX}/${roleId}`)
  return data
}

export async function createRole(roleName: string): Promise<any> {
  const response = await authClient.post(ROLES_PREFIX, { role_name: roleName })
  return response.data
}

export async function updateRole(roleId: string, roleName: string): Promise<any> {
  const response = await authClient.put(`${ROLES_PREFIX}/${roleId}`, { role_name: roleName })
  return response.data
}

export async function deleteRole(roleId: string): Promise<void> {
  const response = await authClient.delete(`${ROLES_PREFIX}/${roleId}`)
  return
}

export async function grantRole(request: GrantRoleRequest): Promise<void> {
  await authClient.post(`${ADMIN_PREFIX}/roles/grant`, request)
}

export async function revokeRole(request: RevokeRoleRequest): Promise<void> {
  await authClient.post(`${ADMIN_PREFIX}/roles/revoke`, request)
}

export async function changeRoles(request: ChangeRolesRequest): Promise<void> {
  await authClient.post(`${ADMIN_PREFIX}/roles/change`, request)
}

export async function transferSuperAdmin(request: TransferSuperAdmin): Promise<void> {
  await authClient.post(`${ADMIN_PREFIX}/transfer-super`, request)
}

export async function softDeleteUser(userId: string): Promise<void> {
  await authClient.post(`${ADMIN_PREFIX}/soft-delete/${userId}`)
}

export async function hardDeleteUser(userId: string): Promise<void> {
  await authClient.post(`${ADMIN_PREFIX}/hard-delete/${userId}`)
}

export async function enableUser(userId: string): Promise<void> {
  await authClient.post(`${ADMIN_PREFIX}/enable/${userId}`)
}

export async function disableUser(userId: string): Promise<void> {
  await authClient.post(`${ADMIN_PREFIX}/disable/${userId}`)
}