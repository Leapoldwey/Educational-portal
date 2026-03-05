import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { createStudentProfile } from '@/modules/student/api/studentApi'
import { createTutorProfile, type TutorGrade, type TutorStage } from '@/modules/tutor/api/tutorApi'
import { setActorType, type ActorType } from '@/shared/utils/actorType'

export function ProfileCreatePage() {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const actor = (searchParams.get('actor') as ActorType) || 'STUDENT'
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [photoFile, setPhotoFile] = useState<File | undefined>(undefined)
  const [photoPreviewUrl, setPhotoPreviewUrl] = useState<string | null>(null)
  const [common, setCommon] = useState({
    display_name: '',
    bio: '',
    phone: '',
    birth_date: '',
    gender: '',
  })
  const [tutorExtra, setTutorExtra] = useState<{
    experience_years: string
    hourly_rate: string
    grade: TutorGrade
    stage: TutorStage
  }>({
    experience_years: '',
    hourly_rate: '',
    grade: 'SCHOOL',
    stage: 'BEGINNER',
  })

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setError(null)
    setIsLoading(true)
    try {
      if (actor === 'TUTOR') {
        await createTutorProfile(
          {
            ...common,
            experience_years: tutorExtra.experience_years ? Number(tutorExtra.experience_years) : undefined,
            hourly_rate: tutorExtra.hourly_rate ? Number(tutorExtra.hourly_rate) : undefined,
            grade: tutorExtra.grade,
            stage: tutorExtra.stage,
          },
          photoFile,
        )
      } else {
        await createStudentProfile(common, photoFile)
      }
      setActorType(actor)
      navigate('/profile')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось создать профиль')
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="max-w-3xl mx-auto py-8 px-4">
      <div className="mb-6">
        <h1 className="text-3xl font-semibold text-gray-900">
          Создание профиля {actor === 'TUTOR' ? 'преподавателя' : 'студента'}
        </h1>
        <p className="text-gray-500 mt-2">Заполните данные, чтобы активировать новый тип профиля.</p>
      </div>
      <form onSubmit={submit} className="bg-white border border-gray-200 rounded-2xl p-6 space-y-4">
        {error && <div className="text-sm text-red-600 bg-red-50 border border-red-100 rounded-lg p-3">{error}</div>}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <input
            value={common.display_name}
            onChange={(e) => setCommon((prev) => ({ ...prev, display_name: e.target.value }))}
            placeholder="Имя"
            className="w-full px-3 py-2 rounded-lg border border-gray-200"
          />
          <input
            value={common.phone}
            onChange={(e) => setCommon((prev) => ({ ...prev, phone: e.target.value }))}
            placeholder="Телефон"
            className="w-full px-3 py-2 rounded-lg border border-gray-200"
          />
          <input
            value={common.birth_date}
            onChange={(e) => setCommon((prev) => ({ ...prev, birth_date: e.target.value }))}
            placeholder="Дата рождения (YYYY-MM-DD)"
            className="w-full px-3 py-2 rounded-lg border border-gray-200"
          />
          <input
            value={common.gender}
            onChange={(e) => setCommon((prev) => ({ ...prev, gender: e.target.value }))}
            placeholder="Пол"
            className="w-full px-3 py-2 rounded-lg border border-gray-200"
          />
          <div className="md:col-span-2">
            <label className="block text-sm text-gray-600 mb-1">Фото профиля</label>
            <div className="flex flex-wrap items-center gap-3">
              {photoPreviewUrl && (
                <img src={photoPreviewUrl} alt="" className="h-16 w-16 rounded-full object-cover border border-gray-200" />
              )}
              <label className="px-3 py-2 rounded-lg border border-gray-200 hover:bg-gray-50 cursor-pointer text-sm">
                Выбрать файл
                <input
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={(event) => {
                    const file = event.target.files?.[0]
                    if (!file) return
                    setPhotoFile(file)
                    setPhotoPreviewUrl(URL.createObjectURL(file))
                    event.currentTarget.value = ''
                  }}
                />
              </label>
            </div>
          </div>
          <textarea
            value={common.bio}
            onChange={(e) => setCommon((prev) => ({ ...prev, bio: e.target.value }))}
            placeholder="Коротко о себе"
            className="w-full px-3 py-2 rounded-lg border border-gray-200 min-h-[100px] md:col-span-2"
          />
        </div>
        {actor === 'TUTOR' && (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4 border-t border-gray-100 pt-4">
            <input
              type="number"
              min={0}
              value={tutorExtra.experience_years}
              onChange={(e) => setTutorExtra((prev) => ({ ...prev, experience_years: e.target.value }))}
              placeholder="Опыт (лет)"
              className="w-full px-3 py-2 rounded-lg border border-gray-200"
            />
            <input
              type="number"
              min={0}
              value={tutorExtra.hourly_rate}
              onChange={(e) => setTutorExtra((prev) => ({ ...prev, hourly_rate: e.target.value }))}
              placeholder="Ставка (₽/час)"
              className="w-full px-3 py-2 rounded-lg border border-gray-200"
            />
            <select
              value={tutorExtra.grade}
              onChange={(e) => setTutorExtra((prev) => ({ ...prev, grade: e.target.value as TutorGrade }))}
              className="w-full px-3 py-2 rounded-lg border border-gray-200"
            >
              <option value="SCHOOL">SCHOOL</option>
              <option value="UNIVERSITY">UNIVERSITY</option>
            </select>
            <select
              value={tutorExtra.stage}
              onChange={(e) => setTutorExtra((prev) => ({ ...prev, stage: e.target.value as TutorStage }))}
              className="w-full px-3 py-2 rounded-lg border border-gray-200"
            >
              <option value="BEGINNER">BEGINNER</option>
              <option value="MIDDLE">MIDDLE</option>
              <option value="ADVANCED">ADVANCED</option>
            </select>
          </div>
        )}
        <div className="flex flex-wrap gap-3">
          <button
            type="submit"
            disabled={isLoading}
            className="px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-50"
          >
            {isLoading ? 'Создание...' : 'Создать профиль'}
          </button>
          <button
            type="button"
            onClick={() => navigate('/profile')}
            className="px-4 py-2 rounded-lg border border-gray-200 hover:bg-gray-50"
          >
            Отмена
          </button>
        </div>
      </form>
    </div>
  )
}
