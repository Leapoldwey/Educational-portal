export interface Pageable {
  page: number
  size: number
  sort?: string[]
}

export interface SortObject {
  empty: boolean
  sorted: boolean
  unsorted: boolean
}

export interface PageableObject {
  offset: number
  sort: SortObject
  paged: boolean
  pageNumber: number
  pageSize: number
  unpaged: boolean
}

export interface Page<T> {
  totalElements: number
  totalPages: number
  size: number
  content: T[]
  number: number
  sort: SortObject
  numberOfElements: number
  first: boolean
  last: boolean
  pageable: PageableObject
  empty: boolean
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  email: string
  password: string
  name?: string
}

export interface TokenResponse {
  accessToken: string
  refreshToken?: string
  expiresIn?: number
}

export interface User {
  id: string
  email: string
  roles?: string[]
  created_at?: string
  last_login?: string
}

export interface UserDto {
  id: string
  email: string
  password?: string
  status: string
  roles: string[]
  created_at: string
  last_login?: string
}

export interface PageUserDto extends Page<UserDto> {}

export interface UserEmailDto {
  id: string
  email: string
}

export interface RoleDto {
  id: string
  name: string
}

export interface PageRoleDto extends Page<RoleDto> {}

export interface CreatingRole {
  role_name: string
}

export interface UpdatingRole {
  role_name: string
}

export interface CreatingUser {
  email: string
  password: string
}

export interface ChangePassword {
  old_password: string
  new_password: string
}

export interface ChangeEmail {
  new_email: string
}

export interface ForgotEmail {
  email: string
}

export interface Signin {
  email: string
  password: string
}

export interface ConfirmRequest {
  token: string
  type: string
  params: Record<string, string>
}

export interface GrantRoleRequest {
  target_id: string
  role_name: string
}

export interface RevokeRoleRequest {
  target_id: string
  role_name: string
}

export interface ChangeRolesRequest {
  target_id: string
  roles: string[]
}

export interface TransferSuperAdmin {
  operator_id: string
  target_id: string
}

export interface TokenResponseBackend {
  access_token: string
  expires_in?: string
}
