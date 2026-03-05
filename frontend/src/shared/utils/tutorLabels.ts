import type { TutorGrade, TutorStage } from '@/modules/tutor/api/tutorApi'

export function formatGrade(value?: TutorGrade | TutorGrade[]): string {
  if (!value) return '—'
  const first = Array.isArray(value) ? value[0] : value
  switch (first) {
    case 'SCHOOL':
      return 'Школа'
    case 'UNIVERSITY':
      return 'Университет'
    default:
      return String(first)
  }
}

export function formatStage(value?: TutorStage | TutorStage[]): string {
  if (!value) return '—'
  const first = Array.isArray(value) ? value[0] : value
  switch (first) {
    case 'BEGINNER':
      return 'Начинающий'
    case 'MIDDLE':
      return 'Средний'
    case 'ADVANCED':
      return 'Продвинутый'
    default:
      return String(first)
  }
}
