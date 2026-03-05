import { reviewClient } from '@/shared/api/clients'

export interface TutorRatingDto {
  tutorId: string
  avgRating: number
  reviewsCount: number
  lastUpdated?: string
}

type TutorRatingRaw = {
  tutor_id?: string
  avg_rating?: number
  reviews_count?: number
  last_updated?: string
}

export interface ReviewDto {
  id: string
  tutorId: string
  studentId: string
  studentName?: string
  username?: string
  bookingId?: string
  rating: number
  text: string
  visible: boolean
  createdAt: string
  updatedAt: string
}

export interface PageReviewDto {
  totalElements: number
  totalPages: number
  size: number
  content: ReviewDto[]
  number: number
  numberOfElements?: number
  first: boolean
  last: boolean
  empty: boolean
}

type ReviewDtoRaw = {
  id: string
  tutor_id: string
  student_id: string
  student_name?: string
  username?: string
  booking_id?: string
  rating: number
  text: string
  visible: boolean
  created_at: string
  updated_at: string
}

type PageReviewDtoRaw = Omit<PageReviewDto, 'content'> & { content: ReviewDtoRaw[] }

function mapReview(raw: ReviewDtoRaw): ReviewDto {
  return {
    id: raw.id,
    tutorId: raw.tutor_id,
    studentId: raw.student_id,
    studentName: raw.student_name,
    username: raw.username,
    bookingId: raw.booking_id,
    rating: raw.rating,
    text: raw.text,
    visible: raw.visible,
    createdAt: raw.created_at,
    updatedAt: raw.updated_at,
  }
}

export interface CreateReviewRequest {
  tutor_id: string
  booking_id: string
  rating: number
  text: string
  visible?: boolean
}

export interface UpdateReviewRequest {
  rating?: number
  text?: string
  visible?: boolean
}

export async function getTutorRating(tutorId: string) {
  const { data } = await reviewClient.get<TutorRatingRaw>(`/api/v1/aggregates/${tutorId}/rating`)
  return {
    tutorId: data.tutor_id || tutorId,
    avgRating: data.avg_rating ?? 0,
    reviewsCount: data.reviews_count ?? 0,
    lastUpdated: data.last_updated,
  } as TutorRatingDto
}

export async function getTutorReviews(tutorId: string, page = 0, size = 10) {
  const params = new URLSearchParams({
    page: page.toString(),
    size: size.toString(),
  })
  const { data } = await reviewClient.get<PageReviewDtoRaw>(
    `/api/v1/reviews/by-tutor/${tutorId}?${params}`
  )
  return {
    ...data,
    content: (data.content || []).map(mapReview),
  } as PageReviewDto
}

export async function getMyReviews(page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const candidates = [
    `/api/v1/reviews/my?${params}`,
    `/api/v1/reviews/by-student/me?${params}`,
  ]
  for (const url of candidates) {
    try {
      const { data } = await reviewClient.get<PageReviewDtoRaw>(url)
      return {
        ...data,
        content: (data.content || []).map(mapReview),
      } as PageReviewDto
    } catch {
      
    }
  }
  return { totalElements: 0, totalPages: 0, size, content: [], number: page, first: true, last: true, empty: true }
}

export async function getStudentReviews(studentId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await reviewClient.get<PageReviewDtoRaw>(
    `/api/v1/reviews/by-student/${studentId}?${params}`
  )
  return {
    ...data,
    content: (data.content || []).map(mapReview),
  } as PageReviewDto
}

export async function createReview(payload: CreateReviewRequest) {
  try {
    const { data } = await reviewClient.post<ReviewDtoRaw>(`/api/v1/reviews`, payload)
    return mapReview(data)
  } catch (error: any) {
    const message = error?.response?.data?.message || error?.message || 'Ошибка создания отзыва'
    throw new Error(message)
  }
}

export async function updateReview(reviewId: string, payload: UpdateReviewRequest) {
  const { data } = await reviewClient.put<ReviewDtoRaw>(`/api/v1/reviews/${reviewId}`, payload)
  return mapReview(data)
}

export async function reportReview(reviewId: string) {
  await reviewClient.post(`/api/v1/reviews/${reviewId}/report`)
}

export async function verifyReview(reviewId: string) {
  const { data } = await reviewClient.post<ReviewDtoRaw>(`/api/v1/reviews/${reviewId}/verify`)
  return mapReview(data)
}

export async function deleteReview(reviewId: string) {
  await reviewClient.delete(`/api/v1/reviews/${reviewId}`)
}

export async function getReportedReviews(page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await reviewClient.get<PageReviewDtoRaw>(`/api/v1/reviews/reported?${params}`)
  return {
    ...data,
    content: (data.content || []).map(mapReview),
  } as PageReviewDto
}
