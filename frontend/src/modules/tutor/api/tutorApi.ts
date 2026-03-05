
import { tutorClient } from '@/shared/api/clients'
import type {
  SubjectDto,
  PageSubjectDto,
  CreatingSubject,
  UpdatingSubject,
  TutorSubjectDto,
  PageTutorSubjectDto,
  TutorExperienceDto,
  PageTutorExperienceDto,
  TutorCredentialDto,
  PageTutorCredentialDto,
  Pageable
} from '@/modules/tutor/types/types'

const TUTOR_PREFIX = '/api/v1'

export type TutorGrade = 'SCHOOL' | 'UNIVERSITY'
export type TutorStage = 'BEGINNER' | 'MIDDLE' | 'ADVANCED'
export type TutorSearchSort =
  | 'SCORE_DESC'
  | 'RELEVANCE'
  | 'RATING_DESC'
  | 'PRICE_ASC'
  | 'PRICE_DESC'
  | 'EXPERIENCE_DESC'

export type TutorProfileStatus = 'DRAFT' | 'ACTIVE' | 'BLOCKED' | 'ARCHIVED'

export interface TutorProfileDto {
  id: string
  user_id: string
  display_name?: string
  avatar_url?: string
  birth_date?: string
  gender?: string
  experience_years?: number
  bio?: string
  hourly_rate?: number
  languages?: string[]
  location?: { city?: string; region?: string; country?: string } | string
  grade?: TutorGrade | TutorGrade[]
  stage?: TutorStage | TutorStage[]
  status?: string
  visible?: boolean
  views?: number
  orders_count?: number
  experiences?: TutorExperienceDto[]
  credentials?: TutorCredentialDto[]
  subjects?: Array<{ id?: string; subject_id?: string; subjectName?: string; code?: string }>
  rating?: number
  rating_count?: number
  created_at?: string
  updated_at?: string
}

export interface TutorSearchRequest {
  query?: string
  subject_codes?: string[]
  subject_names?: string[]
  subject_level?: string
  languages?: string[]
  min_hourly_rate?: number
  max_hourly_rate?: number
  min_rating?: number
  min_experience_years?: number
  grade?: TutorGrade
  stage?: TutorStage
  position?: string
  sort?: TutorSearchSort
  page: number
  size: number
}

export interface TutorSearchResultDto {
  id: string
  display_name?: string
  hourly_rate?: number
  avg_rating?: number
  experience_years?: number
  grade?: TutorGrade
  stage?: TutorStage
  subject_names?: string[]
  city?: string
}

export interface PageTutorSearchResultDto {
  totalElements: number
  totalPages: number
  size: number
  content: TutorSearchResultDto[]
  number: number
  first?: boolean
  last?: boolean
  empty?: boolean
}

export interface CredentialAttachmentInitRequest {
  filename: string
  content_type: string
  size: number
}

export interface CredentialAttachmentInitResponse {
  attachment_id: string
  upload_url: string
  expires_at?: string
  storage_key?: string
}

export interface CredentialAttachmentCompleteRequest {
  attachment_id: string
  size: number
}

export interface CredentialAttachmentCompleteResponse {
  attachment_id: string
  storage_key?: string
}

export async function getSubjectsPage(
  pageable: Pageable = { page: 0, size: 20 }
): Promise<PageSubjectDto> {
  const params = new URLSearchParams({
    page: pageable.page.toString(),
    size: pageable.size.toString(),
    ...(pageable.sort && { sort: pageable.sort.join(',') })
  })
  
  const { data } = await tutorClient.get<PageSubjectDto>(`${TUTOR_PREFIX}/subjects?${params}`)
  return data
}

export async function getSubjectById(id: string): Promise<SubjectDto> {
  const { data } = await tutorClient.get<SubjectDto>(`${TUTOR_PREFIX}/subjects/${id}`)
  return data
}

export async function getSubjectByCode(code: string): Promise<SubjectDto> {
  const { data } = await tutorClient.get<SubjectDto>(`${TUTOR_PREFIX}/subjects/code/${code}`)
  return data
}

export async function createSubject(payload: CreatingSubject): Promise<SubjectDto> {
  const { data } = await tutorClient.post<SubjectDto>(`${TUTOR_PREFIX}/subjects`, payload)
  return data
}

export async function updateSubject(id: string, payload: UpdatingSubject): Promise<SubjectDto> {
  const { data } = await tutorClient.put<SubjectDto>(`${TUTOR_PREFIX}/subjects/${id}`, payload)
  return data
}

export async function deleteSubject(id: string) {
  await tutorClient.delete(`${TUTOR_PREFIX}/subjects/${id}`)
}

export async function getTutorSubjectsPage(
  pageable: Pageable = { page: 0, size: 20 }
): Promise<PageTutorSubjectDto> {
  const params = new URLSearchParams({
    page: pageable.page.toString(),
    size: pageable.size.toString(),
    ...(pageable.sort && { sort: pageable.sort.join(',') })
  })
  
  const { data } = await tutorClient.get<PageTutorSubjectDto>(`${TUTOR_PREFIX}/tutor-subjects?${params}`)
  return data
}

export async function getTutorSubjectById(id: string): Promise<TutorSubjectDto> {
  const { data } = await tutorClient.get<TutorSubjectDto>(`${TUTOR_PREFIX}/tutor-subjects/${id}`)
  return data
}

export async function getTutorExperiencesPage(
  tutorId: string,
  pageable: Pageable = { page: 0, size: 20 }
): Promise<PageTutorExperienceDto> {
  const params = new URLSearchParams({
    page: pageable.page.toString(),
    size: pageable.size.toString(),
    ...(pageable.sort && { sort: pageable.sort.join(',') })
  })
  
  const { data } = await tutorClient.get<PageTutorExperienceDto>(
    `${TUTOR_PREFIX}/experiences/tutor/${tutorId}?${params}`
  )
  return data
}

export async function getTutorCredentialsPage(
  tutorId: string,
  pageable: Pageable = { page: 0, size: 20 }
): Promise<PageTutorCredentialDto> {
  const params = new URLSearchParams({
    page: pageable.page.toString(),
    size: pageable.size.toString(),
    ...(pageable.sort && { sort: pageable.sort.join(',') })
  })
  
  const { data } = await tutorClient.get<PageTutorCredentialDto>(
    `${TUTOR_PREFIX}/credentials/tutor/${tutorId}?${params}`
  )
  return data
}

export async function getTutorById(id: string): Promise<any> {
  const { data } = await tutorClient.get(`/api/v1/tutors/${id}`)
  return data
}

export async function getMyTutorProfile(): Promise<TutorProfileDto> {
  const { data } = await tutorClient.get<TutorProfileDto>(`/api/v1/tutors/me`)
  return data
}

export async function createTutorProfile(payload: Partial<TutorProfileDto>, photo?: File) {
  const form = new FormData()
  form.append('body', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  if (photo) form.append('photo', photo)
  const { data } = await tutorClient.post<TutorProfileDto>(`/api/v1/tutors`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return data
}

export async function updateTutorProfile(id: string, payload: Partial<TutorProfileDto>, photo?: File) {
  const form = new FormData()
  form.append('body', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  if (photo) {
    form.append('photo', photo)
  }
  const { data } = await tutorClient.put<TutorProfileDto>(`/api/v1/tutors/${id}`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return data
}

export async function getTutorsPage(
  page = 0,
  size = 12
): Promise<{ content: any[]; totalPages: number; totalElements: number }> {
  const params = new URLSearchParams({
    page: page.toString(),
    size: size.toString(),
  })
  const { data } = await tutorClient.get(`/api/v1/tutors?${params}`)
  return data
}

export async function searchTutors(payload: TutorSearchRequest): Promise<PageTutorSearchResultDto> {
  const { data } = await tutorClient.post<PageTutorSearchResultDto>(`/api/v1/tutors/search`, payload)
  return data
}

export async function getTutorsByStatus(
  status: TutorProfileStatus,
  page = 0,
  size = 20,
): Promise<{ content: TutorProfileDto[]; totalElements: number; totalPages: number }> {
  const { data } = await tutorClient.get(`/api/v1/tutors/status`, {
    params: { status, page, size },
  })
  return data
}

export async function createTutorExperience(payload: Partial<TutorExperienceDto>) {
  const { data } = await tutorClient.post<TutorExperienceDto>(`${TUTOR_PREFIX}/experiences`, payload)
  return data
}

export async function createTutorSubject(payload: {
  subject_id: string
  level?: string
  hourly_rate?: number
  note?: string
  is_active?: boolean
}) {
  const { data } = await tutorClient.post<TutorSubjectDto>(`${TUTOR_PREFIX}/tutor-subjects`, payload)
  return data
}

export async function updateTutorSubject(
  id: string,
  payload: {
    subject_id?: string
    level?: string
    hourly_rate?: number
    note?: string
    is_active?: boolean
  },
) {
  const { data } = await tutorClient.put<TutorSubjectDto>(`${TUTOR_PREFIX}/tutor-subjects/${id}`, payload)
  return data
}

export async function updateTutorExperience(id: string, payload: Partial<TutorExperienceDto>) {
  const { data } = await tutorClient.put<TutorExperienceDto>(`${TUTOR_PREFIX}/experiences/${id}`, payload)
  return data
}

export async function createTutorCredential(payload: { type: string; attachment_id: string }) {
  const { data } = await tutorClient.post<TutorCredentialDto>(`${TUTOR_PREFIX}/credentials`, payload)
  return data
}

export async function updateTutorCredential(id: string, payload: { type?: string; attachment_id?: string }) {
  const { data } = await tutorClient.put<TutorCredentialDto>(`${TUTOR_PREFIX}/credentials/${id}`, payload)
  return data
}

export async function initTutorCredentialAttachment(payload: CredentialAttachmentInitRequest) {
  const candidates = [
    `${TUTOR_PREFIX}/credentials/attachments/init`,
    `${TUTOR_PREFIX}/credentials//attachments/init`,
  ]
  let lastError: unknown = null
  for (const url of candidates) {
    try {
      const { data } = await tutorClient.post<any>(url, payload)
      const attachment_id = data?.attachment_id || data?.attachmentId || data?.id
      const upload_url = data?.upload_url || data?.uploadUrl || data?.presignedUrl || data?.url
      if (!attachment_id || !upload_url) throw new Error('Некорректный ответ init для сертификата')
      return { attachment_id, upload_url, storage_key: data?.storage_key || data?.storageKey } as CredentialAttachmentInitResponse
    } catch (error) {
      lastError = error
    }
  }
  throw (lastError ?? new Error('Не удалось инициализировать загрузку сертификата'))
}

export async function completeTutorCredentialAttachment(payload: CredentialAttachmentCompleteRequest) {
  const candidates = [
    `${TUTOR_PREFIX}/credentials/attachments/complete`,
    `${TUTOR_PREFIX}/credentials//attachments/complete`,
  ]
  let lastError: unknown = null
  for (const url of candidates) {
    try {
      const { data } = await tutorClient.post<any>(url, payload)
      return {
        attachment_id: data?.attachment_id || data?.attachmentId || data?.id || payload.attachment_id,
        storage_key: data?.storage_key || data?.storageKey || data?.key,
      } as CredentialAttachmentCompleteResponse
    } catch (error) {
      lastError = error
    }
  }
  throw (lastError ?? new Error('Не удалось завершить загрузку сертификата'))
}

export interface CredentialOpenResponse {
  url: string
  presigned_url?: string
  download_url?: string
}

export async function openTutorCredential(credentialId: string) {
  const { data } = await tutorClient.get<CredentialOpenResponse>(
    `${TUTOR_PREFIX}/credentials/${credentialId}/open`
  )
  return data
}

export async function downloadCredential(credentialId: string): Promise<void> {
  const { apiConfig } = await import('@/shared/api/config')
  const { downloadFile } = await import('@/shared/utils/fileDownload')
  await downloadFile(
    `${apiConfig.tutor}/api/v1/credentials/${credentialId}/download`,
    {
      defaultFilename: 'credential',
    }
  )
}

export interface AvatarUrlResponse {
  url: string
}

export async function getTutorAvatarUrl(tutorId: string) {
  const { data } = await tutorClient.get<AvatarUrlResponse>(`/api/v1/tutors/${tutorId}/avatar/url`)
  return data.url
}

export async function deleteTutorExperience(id: string) {
  await tutorClient.delete(`${TUTOR_PREFIX}/experiences/${id}`)
}

export async function deleteTutorCredential(id: string) {
  await tutorClient.delete(`${TUTOR_PREFIX}/credentials/${id}`)
}

export async function softDeleteTutorSubject(id: string) {
  await tutorClient.delete(`${TUTOR_PREFIX}/tutor-subjects/soft-delete/${id}`)
}

export async function getDraftTutors(page = 0, size = 20) {
  const { data } = await tutorClient.get<{ content: TutorProfileDto[]; totalElements: number; totalPages: number }>(
    `/api/v1/tutors/draft`,
    { params: { page, size } },
  )
  return data
}

export async function activateTutorProfile(tutorId: string) {
  await tutorClient.post(`/api/v1/tutors/${tutorId}/activate`)
}

export async function activateAllDraftTutors() {
  await tutorClient.post(`/api/v1/tutors/activate-all-draft`)
}

export async function softDeleteTutorProfile(tutorId: string) {
  await tutorClient.delete(`/api/v1/tutors/soft-delete/${tutorId}`)
}

export async function getTutorByUserId(userId: string) {
  const { data } = await tutorClient.get<TutorProfileDto>(`/api/v1/tutors/by-user/${userId}`)
  return data
}