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

export interface SubjectDto {
  id: string
  code: string
  name: string
  category: string
  description: string
  created_at: string
  updated_at: string
}

export interface PageSubjectDto extends Page<SubjectDto> {}

export interface CreatingSubject {
  name: string
  category: string
  description: string
}

export interface CreatedSubject {
  id: string
  code: string
  name: string
  category: string
  description: string
  created_at: string
  updated_at: string
}

export interface UpdatingSubject {
  name: string
  category: string
  description: string
}

export interface UpdatedSubject {
  id: string
  code: string
  name: string
  category: string
  description: string
  created_at: string
  updated_at: string
}

export interface TutorSubjectDto {
  id: string
  tutor_id: string
  subject_id: string
  level: string
  hourly_rate: number
  note: string
  is_active: boolean
  created_at: string
  updated_at: string
}

export interface PageTutorSubjectDto extends Page<TutorSubjectDto> {}

export interface CreatingTutorSubject {
  subject_id: string
  level: string
  hourly_rate: number
  note: string
  is_active: boolean
}

export interface CreatedTutorSubject {
  id: string
  tutor_id: string
  subject_id: string
  level: string
  hourly_rate: number
  note: string
  is_active: boolean
  created_at: string
  updated_at: string
}

export interface UpdatingTutorSubject {
  subject_id: string
  level: string
  hourly_rate: number
  note: string
  is_active: boolean
}

export interface UpdatedTutorSubject {
  id: string
  tutor_id: string
  subject_id: string
  level: string
  hourly_rate: number
  note: string
  is_active: boolean
  created_at: string
  updated_at: string
}

export interface TutorExperienceDto {
  id: string
  tutor_id: string
  position: string
  organization: string
  start_date: string
  end_date: string
  description: string
  orderIndex: number
}

export interface PageTutorExperienceDto extends Page<TutorExperienceDto> {}

export interface CreatingTutorExperience {
  position: string
  organization: string
  start_date: string
  end_date: string
  description: string
  orderIndex: number
}

export interface CreatedTutorExperience {
  id: string
  tutor_id: string
  position: string
  organization: string
  start_date: string
  end_date: string
  description: string
  orderIndex: number
}

export interface UpdatingTutorExperience {
  position: string
  organization: string
  start_date: string
  end_date: string
  description: string
  orderIndex: number
}

export interface UpdatedTutorExperience {
  id: string
  tutor_id: string
  position: string
  organization: string
  start_date: string
  end_date: string
  description: string
  orderIndex: number
}

export interface TutorCredentialDto {
  id: string
  tutor_id: string
  type: string
  attachment_id?: string
  file_url?: string
  uploaded_at: string
  verified: boolean
}

export interface PageTutorCredentialDto extends Page<TutorCredentialDto> {}

export interface CreatingTutorCredential {
  type: string
  attachment_id: string
}

export interface CreatedTutorCredential {
  id: string
  tutor_id: string
  type: string
  attachment_id?: string
  file_url?: string
  uploaded_at: string
  verified: boolean
}

export interface UpdatingTutorCredential {
  type: string
  attachment_id: string
}

export interface UpdatedTutorCredential {
  id: string
  tutor_id: string
  type: string
  attachment_id?: string
  file_url?: string
  uploaded_at: string
  verified: boolean
}