import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '@/modules/auth/api/useAuth'
import { changeEmail, changePassword } from '@/modules/auth/api/adminApi'
import { getActorType, setActorType, type ActorType } from '@/shared/utils/actorType'
import { getMyProfile as getMyStudentProfile, updateStudent, type StudentProfileDto } from '@/modules/student/api/studentApi'
import { getMyTutorProfile, updateTutorProfile, type TutorProfileDto } from '@/modules/tutor/api/tutorApi'
import { formatDateTime } from '@/shared/utils/formatters'

export function UserProfilePage() {
  const navigate = useNavigate()
  const { user } = useAuth()

  const [actorType, setActorTypeState] = useState<ActorType>(getActorType() ?? 'STUDENT')
  const [activeTab, setActiveTab] = useState<'profile' | 'confidentiality' | 'support'>('profile')
  const [isEditing, setIsEditing] = useState(false)
  const [isSaving, setIsSaving] = useState(false)

  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  const [studentProfile, setStudentProfile] = useState<StudentProfileDto | null>(null)
  const [tutorProfile, setTutorProfile] = useState<TutorProfileDto | null>(null)
  const [editStudent, setEditStudent] = useState<Partial<StudentProfileDto>>({})
  const [editTutor, setEditTutor] = useState<Partial<TutorProfileDto>>({})

  const [studentPhotoFile, setStudentPhotoFile] = useState<File | null>(null)
  const [studentPhotoPreview, setStudentPhotoPreview] = useState<string | null>(null)
  const [tutorPhotoFile, setTutorPhotoFile] = useState<File | null>(null)
  const [tutorPhotoPreview, setTutorPhotoPreview] = useState<string | null>(null)

  const [oldPassword, setOldPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [newEmail, setNewEmail] = useState('')

  useEffect(() => {
    setActorType(actorType)
  }, [actorType])

  useEffect(() => {
    const load = async () => {
      setError('')
      try {
        if (actorType === 'STUDENT') {
          const data = await getMyStudentProfile()
          setStudentProfile(data)
          setEditStudent({
            display_name: data.display_name ?? '',
            phone: data.phone ?? '',
            birth_date: data.birth_date ?? '',
            gender: data.gender ?? '',
            bio: data.bio ?? '',
          })
        } else {
          const data = await getMyTutorProfile()
          setTutorProfile(data)
          setEditTutor({
            display_name: data.display_name ?? '',
            birth_date: data.birth_date ?? '',
            gender: data.gender ?? '',
            bio: data.bio ?? '',
            experience_years: data.experience_years,
            hourly_rate: data.hourly_rate,
            grade: data.grade,
            stage: data.stage,
          })
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Не удалось загрузить профиль')
      }
    }
    void load()
  }, [actorType])

  const resetPhotos = () => {
    setStudentPhotoFile(null)
    setStudentPhotoPreview(null)
    setTutorPhotoFile(null)
    setTutorPhotoPreview(null)
  }

  const saveProfile = async () => {
    setIsSaving(true)
    setError('')
    try {
      if (actorType === 'STUDENT' && studentProfile?.id) {
        const updated = await updateStudent(studentProfile.id, editStudent, studentPhotoFile ?? undefined)
        setStudentProfile(updated)
      }
      if (actorType === 'TUTOR' && tutorProfile?.id) {
        const updated = await updateTutorProfile(tutorProfile.id, editTutor, tutorPhotoFile ?? undefined)
        setTutorProfile(updated)
      }
      setMessage('Профиль сохранён')
      setIsEditing(false)
      resetPhotos()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось сохранить профиль')
    } finally {
      setIsSaving(false)
    }
  }

  const handlePasswordChange = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!user?.id) return
    try {
      await changePassword(user.id, oldPassword, newPassword)
      setOldPassword('')
      setNewPassword('')
      setMessage('Пароль изменён')
      setError('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось изменить пароль')
    }
  }

  const handleEmailChange = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!user?.id) return
    try {
      await changeEmail(user.id, newEmail)
      setNewEmail('')
      setMessage('Запрос на смену email отправлен')
      setError('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось изменить email')
    }
  }

  const activeAvatar =
    actorType === 'STUDENT' ? studentPhotoPreview || studentProfile?.avatar_url : tutorPhotoPreview || tutorProfile?.avatar_url
  const activeName =
    actorType === 'STUDENT'
      ? studentProfile?.display_name || user?.email || 'Студент'
      : tutorProfile?.display_name || user?.email || 'Преподаватель'

  return (
    <div className="container mx-auto px-4 py-6 max-w-5xl">
      <h1 className="text-3xl font-semibold text-gray-900 mb-4">Личный кабинет</h1>

      {message && <div className="mb-3 p-3 rounded bg-green-100 text-green-800">{message}</div>}
      {error && <div className="mb-3 p-3 rounded bg-red-100 text-red-800">{error}</div>}

      <div className="grid grid-cols-1 md:grid-cols-[240px_1fr] gap-6">
        <aside className="space-y-3">
          <div className="bg-white border border-gray-200 rounded-2xl p-4">
            <div className="flex items-center gap-3">
              <div className="h-12 w-12 rounded-full bg-gray-100 overflow-hidden flex items-center justify-center">
                {activeAvatar ? (
                  <img src={activeAvatar} alt="" className="h-full w-full object-cover" />
                ) : (
                  <span>{activeName.charAt(0).toUpperCase()}</span>
                )}
              </div>
              <div>
                <div className="font-semibold">{activeName}</div>
                <div className="text-xs text-gray-500">{user?.email}</div>
              </div>
            </div>
            <div className="mt-3 inline-flex rounded-full bg-gray-100 p-1">
              <button
                onClick={() => setActorTypeState('STUDENT')}
                className={`px-3 py-1 text-xs rounded-full ${actorType === 'STUDENT' ? 'bg-white shadow' : ''}`}
              >
                Студент
              </button>
              <button
                onClick={() => setActorTypeState('TUTOR')}
                className={`px-3 py-1 text-xs rounded-full ${actorType === 'TUTOR' ? 'bg-white shadow' : ''}`}
              >
                Преподаватель
              </button>
            </div>
          </div>

          <div className="bg-white border border-gray-200 rounded-2xl p-2">
            {(['profile', 'confidentiality', 'support'] as const).map((tab) => (
              <button
                key={tab}
                onClick={() => setActiveTab(tab)}
                className={`w-full text-left px-3 py-2 rounded-lg text-sm ${activeTab === tab ? 'bg-blue-50 text-blue-700' : 'hover:bg-gray-50'}`}
              >
                {tab === 'profile' ? 'Профиль' : tab === 'confidentiality' ? 'Конфиденциальность' : 'Поддержка'}
              </button>
            ))}
          </div>
        </aside>

        <section className="bg-white border border-gray-200 rounded-2xl p-6 space-y-4">
          {activeTab === 'profile' && (
            <>
              <div className="flex gap-2">
                {!isEditing ? (
                  <button onClick={() => setIsEditing(true)} className="px-3 py-2 border border-gray-200 rounded-lg">
                    Редактировать
                  </button>
                ) : (
                  <>
                    <button onClick={saveProfile} disabled={isSaving} className="px-3 py-2 bg-blue-600 text-white rounded-lg">
                      {isSaving ? 'Сохранение...' : 'Сохранить'}
                    </button>
                    <button onClick={() => { setIsEditing(false); resetPhotos() }} className="px-3 py-2 border border-gray-200 rounded-lg">
                      Отмена
                    </button>
                  </>
                )}
              </div>

              {actorType === 'STUDENT' && !studentProfile && (
                <button onClick={() => navigate('/profile/create?actor=STUDENT')} className="px-3 py-2 bg-blue-600 text-white rounded-lg">
                  Создать профиль студента
                </button>
              )}
              {actorType === 'TUTOR' && !tutorProfile && (
                <button onClick={() => navigate('/profile/create?actor=TUTOR')} className="px-3 py-2 bg-blue-600 text-white rounded-lg">
                  Создать профиль преподавателя
                </button>
              )}

              {actorType === 'STUDENT' && studentProfile && (
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  <div className="md:col-span-2">
                    <label className="text-sm text-gray-600">Фото профиля</label>
                    <div className="mt-1 flex items-center gap-3">
                      {(studentPhotoPreview || studentProfile.avatar_url) && (
                        <img src={studentPhotoPreview || studentProfile.avatar_url} alt="" className="h-14 w-14 rounded-full object-cover border border-gray-200" />
                      )}
                      {isEditing && (
                        <label className="px-3 py-2 border border-gray-200 rounded-lg cursor-pointer text-sm">
                          Выбрать файл
                          <input
                            type="file"
                            accept="image/*"
                            className="hidden"
                            onChange={(e) => {
                              const file = e.target.files?.[0]
                              if (!file) return
                              setStudentPhotoFile(file)
                              setStudentPhotoPreview(URL.createObjectURL(file))
                              e.currentTarget.value = ''
                            }}
                          />
                        </label>
                      )}
                    </div>
                  </div>
                  <input disabled={!isEditing} value={editStudent.display_name ?? ''} onChange={(e) => setEditStudent((s) => ({ ...s, display_name: e.target.value }))} className="px-3 py-2 border border-gray-200 rounded-lg disabled:bg-gray-50" placeholder="Имя" />
                  <input disabled={!isEditing} value={editStudent.phone ?? ''} onChange={(e) => setEditStudent((s) => ({ ...s, phone: e.target.value }))} className="px-3 py-2 border border-gray-200 rounded-lg disabled:bg-gray-50" placeholder="Телефон" />
                  <input disabled={!isEditing} value={editStudent.birth_date ?? ''} onChange={(e) => setEditStudent((s) => ({ ...s, birth_date: e.target.value }))} className="px-3 py-2 border border-gray-200 rounded-lg disabled:bg-gray-50" placeholder="Дата рождения" />
                  <input disabled={!isEditing} value={editStudent.gender ?? ''} onChange={(e) => setEditStudent((s) => ({ ...s, gender: e.target.value }))} className="px-3 py-2 border border-gray-200 rounded-lg disabled:bg-gray-50" placeholder="Пол" />
                  <textarea disabled={!isEditing} value={editStudent.bio ?? ''} onChange={(e) => setEditStudent((s) => ({ ...s, bio: e.target.value }))} className="md:col-span-2 px-3 py-2 border border-gray-200 rounded-lg min-h-[90px] disabled:bg-gray-50" placeholder="О себе" />
                  <p className="md:col-span-2 text-xs text-gray-500">Обновлён: {formatDateTime(studentProfile.updated_at)}</p>
                </div>
              )}

              {actorType === 'TUTOR' && tutorProfile && (
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  <div className="md:col-span-2">
                    <label className="text-sm text-gray-600">Фото профиля</label>
                    <div className="mt-1 flex items-center gap-3">
                      {(tutorPhotoPreview || tutorProfile.avatar_url) && (
                        <img src={tutorPhotoPreview || tutorProfile.avatar_url} alt="" className="h-14 w-14 rounded-full object-cover border border-gray-200" />
                      )}
                      {isEditing && (
                        <label className="px-3 py-2 border border-gray-200 rounded-lg cursor-pointer text-sm">
                          Выбрать файл
                          <input
                            type="file"
                            accept="image/*"
                            className="hidden"
                            onChange={(e) => {
                              const file = e.target.files?.[0]
                              if (!file) return
                              setTutorPhotoFile(file)
                              setTutorPhotoPreview(URL.createObjectURL(file))
                              e.currentTarget.value = ''
                            }}
                          />
                        </label>
                      )}
                    </div>
                  </div>
                  <input disabled={!isEditing} value={editTutor.display_name ?? ''} onChange={(e) => setEditTutor((s) => ({ ...s, display_name: e.target.value }))} className="px-3 py-2 border border-gray-200 rounded-lg disabled:bg-gray-50" placeholder="Имя" />
                  <input disabled={!isEditing} value={String(editTutor.hourly_rate ?? '')} onChange={(e) => setEditTutor((s) => ({ ...s, hourly_rate: e.target.value ? Number(e.target.value) : undefined }))} className="px-3 py-2 border border-gray-200 rounded-lg disabled:bg-gray-50" placeholder="Ставка" />
                  <input disabled={!isEditing} value={String(editTutor.experience_years ?? '')} onChange={(e) => setEditTutor((s) => ({ ...s, experience_years: e.target.value ? Number(e.target.value) : undefined }))} className="px-3 py-2 border border-gray-200 rounded-lg disabled:bg-gray-50" placeholder="Опыт" />
                  <input disabled={!isEditing} value={editTutor.birth_date ?? ''} onChange={(e) => setEditTutor((s) => ({ ...s, birth_date: e.target.value }))} className="px-3 py-2 border border-gray-200 rounded-lg disabled:bg-gray-50" placeholder="Дата рождения" />
                  <textarea disabled={!isEditing} value={editTutor.bio ?? ''} onChange={(e) => setEditTutor((s) => ({ ...s, bio: e.target.value }))} className="md:col-span-2 px-3 py-2 border border-gray-200 rounded-lg min-h-[90px] disabled:bg-gray-50" placeholder="О себе" />
                  <p className="md:col-span-2 text-xs text-gray-500">Обновлён: {formatDateTime(tutorProfile.updated_at)}</p>
                </div>
              )}
            </>
          )}

          {activeTab === 'confidentiality' && (
            <div className="space-y-5">
              <form onSubmit={handlePasswordChange} className="space-y-2">
                <h3 className="font-medium">Смена пароля</h3>
                <input type="password" value={oldPassword} onChange={(e) => setOldPassword(e.target.value)} className="w-full px-3 py-2 border border-gray-200 rounded-lg" placeholder="Старый пароль" />
                <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} className="w-full px-3 py-2 border border-gray-200 rounded-lg" placeholder="Новый пароль" />
                <button type="submit" className="px-3 py-2 bg-blue-600 text-white rounded-lg">Изменить пароль</button>
              </form>
              <form onSubmit={handleEmailChange} className="space-y-2">
                <h3 className="font-medium">Смена email</h3>
                <input type="email" value={newEmail} onChange={(e) => setNewEmail(e.target.value)} className="w-full px-3 py-2 border border-gray-200 rounded-lg" placeholder="Новый email" />
                <button type="submit" className="px-3 py-2 border border-gray-200 rounded-lg">Отправить запрос</button>
              </form>
            </div>
          )}

          {activeTab === 'support' && <p className="text-gray-700">Если нужна помощь, напишите на support@portal.local</p>}
        </section>
      </div>
    </div>
  )
}
