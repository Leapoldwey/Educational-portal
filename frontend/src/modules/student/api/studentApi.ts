import { studentClient } from '@/shared/api/clients'

const PREFIX = '/api/v1/students'

export interface StudentProfileDto {
  id: string
  display_name?: string
  avatar_url?: string
  phone?: string
  timezone?: string
  bio?: string
  birth_date?: string
  gender?: string
  learning_goals?: Record<string, unknown>
  status?: string
  created_at?: string
  updated_at?: string
}

export interface StudentProfileForSearching {
  display_name?: string
  avatar_url?: string
  student_id: string
}

export interface StudentSlimDto {
  display_name?: string
  avatar_url?: string
  student_id: string
}

export interface StudentPreferenceDto {
  notification_email?: boolean
  notification_push?: boolean
  preferred_languages?: { languages: string[] }
  min_price?: number
  max_price?: number
}

export async function getMyProfile() {
  const { data } = await studentClient.get<StudentProfileDto>(`${PREFIX}/me`)
  return data
}

export async function getStudentById(id: string) {
  const { data } = await studentClient.get<StudentProfileDto>(`${PREFIX}/${id}`)
  return data
}

export async function getStudentSlimById(id: string) {
  const { data } = await studentClient.get<StudentSlimDto>(`${PREFIX}/${id}/slim`)
  return data
}

export async function getStudentByUserId(userId: string) {
  const { data } = await studentClient.get<StudentProfileDto>(`${PREFIX}/by-user/${userId}`)
  return data
}

export async function searchStudentsByName(name: string, page = 0, size = 20) {
  const { data } = await studentClient.get<{ content: StudentProfileForSearching[]; totalElements: number; totalPages: number }>(
    `${PREFIX}/search`,
    { params: { name, page, size } },
  )
  return data
}

export async function updateStudent(id: string, payload: Partial<StudentProfileDto>, photo?: File) {
  const form = new FormData()
  form.append('body', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  if (photo) {
    form.append('photo', photo)
  }
  const { data } = await studentClient.put<StudentProfileDto>(`${PREFIX}/${id}`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return data
}

export async function createStudentProfile(payload: Partial<StudentProfileDto>, photo?: File) {
  const form = new FormData()
  form.append('body', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  if (photo) form.append('photo', photo)
  const { data } = await studentClient.post<StudentProfileDto>(`${PREFIX}`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return data
}

export async function getMyPreferences(studentId: string) {
  const { data } = await studentClient.get<StudentPreferenceDto>(`${PREFIX}/${studentId}/preference`)
  return data
}

export async function updateMyPreferences(studentId: string, payload: Partial<StudentPreferenceDto>) {
  const { data } = await studentClient.put<StudentPreferenceDto>(`${PREFIX}/${studentId}/preference`, payload)
  return data
}

export interface AvatarUrlResponse {
  url: string
}

export async function getStudentAvatarUrl(studentId: string) {
  const { data } = await studentClient.get<AvatarUrlResponse>(`${PREFIX}/${studentId}/avatar/url`)
  return data.url
}

export async function activateStudent(studentId: string) {
  const { data } = await studentClient.post<StudentProfileDto>(`${PREFIX}/${studentId}/activate`)
  return data
}

export async function hardDeleteStudent(studentId: string) {
  await studentClient.delete(`${PREFIX}/hard-delete/${studentId}`)
}
