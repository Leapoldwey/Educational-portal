import { useState, useEffect, useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { parseDateTimeToLocal } from '@/shared/utils/dateParsing'
import { useAuth } from '@/modules/auth/api/useAuth'
import { changePassword, changeEmail } from '@/modules/auth/api/adminApi'
import { getActorType, setActorType, type ActorType } from '@/shared/utils/actorType'
import {
  getMyProfile as getMyStudentProfile,
  updateStudent,
  getStudentAvatarUrl,
  getMyPreferences,
  updateMyPreferences,
  type StudentProfileDto,
  type StudentPreferenceDto,
} from '@/modules/student/api/studentApi'
import {
  getMyTutorProfile,
  getTutorExperiencesPage,
  getTutorCredentialsPage,
  getTutorSubjectsPage,
  getSubjectsPage,
  updateTutorProfile,
  createTutorExperience,
  createTutorCredential,
  updateTutorExperience,
  updateTutorCredential,
  initTutorCredentialAttachment,
  completeTutorCredentialAttachment,
  getTutorAvatarUrl,
  createTutorSubject,
  deleteTutorExperience,
  deleteTutorCredential,
  softDeleteTutorSubject,
  updateTutorSubject,
  type TutorProfileDto,
  type TutorGrade,
  type TutorStage,
} from '@/modules/tutor/api/tutorApi'
import {
  getMyMaterials,
  getTutorMaterials,
  initMaterialAttachment,
  completeMaterialAttachment,
  createMaterial,
  updateMaterial,
  assignMaterialRecipients,
  getMaterialRecipients,
  removeMaterialRecipients,
  deleteMaterial,
  type MaterialDto,
  type MaterialRecipientDto,
  type Visibility,
} from '@/modules/material/api/materialApi'
import { getTutorRating, getTutorReviews, reportReview, type ReviewDto } from '@/modules/review/api/reviewApi'
import type { TutorExperienceDto, TutorCredentialDto, TutorSubjectDto, SubjectDto } from '@/modules/tutor/types/types'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { uploadFileToUrl } from '@/shared/utils/uploadFileToUrl'
import { searchStudentsByName, getStudentSlimById } from '@/modules/student/api/studentApi'
import { formatDateOnly, formatDateTime } from '@/shared/utils/formatters'
import { formatGrade, formatStage } from '@/shared/utils/tutorLabels'
import { BookingsPage } from '@/modules/schedule/pages/BookingsPage'
import { SchedulePage } from '@/modules/schedule/pages/SchedulePage'
import { createStudentReminder, getMyStudentReminders, updateStudentReminder, deleteStudentReminder } from '@/modules/schedule/api/scheduleApi'
import { ConfirmDialog } from '@/shared/components/ConfirmDialog'
import { SupportTabContent } from '@/modules/support/components/SupportTabContent'

export function UserProfile() {
  const navigate = useNavigate()
  const { user } = useAuth()
  const { error: profileError, handleError, clearError } = useErrorHandler()
  const [oldPassword, setOldPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [newEmail, setNewEmail] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [studentPhotoFile, setStudentPhotoFile] = useState<File | null>(null)
  const [studentPhotoPreview, setStudentPhotoPreview] = useState<string | null>(null)
  const [tutorPhotoFile, setTutorPhotoFile] = useState<File | null>(null)
  const [tutorPhotoPreview, setTutorPhotoPreview] = useState<string | null>(null)
  const [activeAvatarFailed, setActiveAvatarFailed] = useState(false)
  const [studentAvatarFailed, setStudentAvatarFailed] = useState(false)
  const [tutorAvatarFailed, setTutorAvatarFailed] = useState(false)
  const [studentAvatarUrl, setStudentAvatarUrl] = useState<string | null>(null)
  const [tutorAvatarUrl, setTutorAvatarUrl] = useState<string | null>(null)
  const [activeTab, setActiveTab] = useState<'profile' | 'materials' | 'schedule' | 'preferences' | 'confidentiality' | 'support'>('profile')
  const [actorType, setActorTypeState] = useState<ActorType>(getActorType() ?? 'STUDENT')
  const [studentProfile, setStudentProfile] = useState<StudentProfileDto | null>(null)
  const [tutorProfile, setTutorProfile] = useState<TutorProfileDto | null>(null)
  const [materials, setMaterials] = useState<MaterialDto[]>([])
  const [isEditing, setIsEditing] = useState(false)
  const [isExperienceEditing, setIsExperienceEditing] = useState(false)
  const [isCredentialEditing, setIsCredentialEditing] = useState(false)
  const [isSubjectEditing, setIsSubjectEditing] = useState(false)
  const [showCreateMaterialModal, setShowCreateMaterialModal] = useState(false)
  const [editingMaterial, setEditingMaterial] = useState<MaterialDto | null>(null)
  const [editMaterialForm, setEditMaterialForm] = useState({ title: '', description: '', visibility: 'PRIVATE' as Visibility })
  const [editRecipientQuery, setEditRecipientQuery] = useState('')
  const [editRecipientSearchResults, setEditRecipientSearchResults] = useState<
    Array<{ studentId: string; displayName?: string; avatarUrl?: string }>
  >([])
  const [editSelectedRecipients, setEditSelectedRecipients] = useState<Array<{ studentId: string; displayName?: string; avatarUrl?: string }>>([])
  const [materialRecipients, setMaterialRecipients] = useState<MaterialRecipientDto[]>([])
  const [materialRecipientNames, setMaterialRecipientNames] = useState<Record<string, { displayName?: string; avatarUrl?: string }>>({})
  const [recipientQuery, setRecipientQuery] = useState('')
  const [recipientSearchResults, setRecipientSearchResults] = useState<
    Array<{ studentId: string; displayName?: string; avatarUrl?: string }>
  >([])
  const [selectedRecipients, setSelectedRecipients] = useState<Array<{ studentId: string; displayName?: string; avatarUrl?: string }>>([])
  const [isSearchingRecipients, setIsSearchingRecipients] = useState(false)
  const [materialFormError, setMaterialFormError] = useState<string | null>(null)
  const [, setExperienceError] = useState<string | null>(null)
  const [, setCredentialError] = useState<string | null>(null)
  const [, setSubjectError] = useState<string | null>(null)
  const [rating, setRating] = useState<{ avgRating?: number; reviewsCount?: number } | null>(null)
  const [tutorExperiences, setTutorExperiences] = useState<TutorExperienceDto[]>([])
  const [tutorCredentials, setTutorCredentials] = useState<TutorCredentialDto[]>([])
  const [tutorSubjects, setTutorSubjects] = useState<TutorSubjectDto[]>([])
  const [subjects, setSubjects] = useState<SubjectDto[]>([])
  const [editStudent, setEditStudent] = useState<Partial<StudentProfileDto>>({})
  const [editTutor, setEditTutor] = useState<Partial<TutorProfileDto>>({})
  const [recentReviews, setRecentReviews] = useState<ReviewDto[]>([])
  const [showAllExperiences, setShowAllExperiences] = useState(false)
  const [showAllCredentials, setShowAllCredentials] = useState(false)
  const [showAllSubjects, setShowAllSubjects] = useState(false)
  const [credentialUploadState, setCredentialUploadState] = useState<
    Record<string, { uploading: boolean; progress: number; verified: boolean }>
  >({})
  const [reminders, setReminders] = useState<Array<{ id: string; start_time: string; end_time: string; title: string; note?: string }>>([])
  const [newReminder, setNewReminder] = useState({ start_time: '', end_time: '', title: '', note: '' })
  const [editingReminderId, setEditingReminderId] = useState<string | null>(null)
  const [editingReminder, setEditingReminder] = useState({ start_time: '', end_time: '', title: '', note: '' })
  const [reminderError, setReminderError] = useState<string | null>(null)
  const [uploadState, setUploadState] = useState<{
    fileName: string
    progress: number
    attachmentId?: string
    verified: boolean
    uploading: boolean
  } | null>(null)
  const [newMaterial, setNewMaterial] = useState<{
    title: string
    description: string
    visibility: Visibility
    recipients: string
  }>({
    title: '',
    description: '',
    visibility: 'PRIVATE',
    recipients: '',
  })
  const [pendingActorType, setPendingActorType] = useState<ActorType | null>(null)
  const [isActorSwitchConfirmOpen, setIsActorSwitchConfirmOpen] = useState(false)
  const [studentPreferences, setStudentPreferences] = useState<StudentPreferenceDto | null>(null)
  const [preferencesForm, setPreferencesForm] = useState({ min_price: '', max_price: '' })
  const [preferencesSaving, setPreferencesSaving] = useState(false)
  const [preferencesError, setPreferencesError] = useState<string | null>(null)
  const [reportReviewId, setReportReviewId] = useState<string | null>(null)
  const [reportingReviewId, setReportingReviewId] = useState<string | null>(null)

  const handlePasswordChange = async (e: React.FormEvent) => {
    e.preventDefault()
    try {
      if (!user?.id) return
      
      await changePassword(user.id, oldPassword, newPassword)
      setMessage('Пароль был успешно изменен!')
      setError('')
      setOldPassword('')
      setNewPassword('')
    } catch (err) {
      setError('Failed to change password')
      setMessage('')
    }
  }

  const handleEmailChange = async (e: React.FormEvent) => {
    e.preventDefault()
    try {
      if (!user?.id) return
      
      await changeEmail(user.id, newEmail)
      setMessage('Создан запрос на смену пароля. Пожалуйста, проверте вашу почту.')
      setError('')
      setNewEmail('')
    } catch (err) {
      setError('Failed to change email')
      setMessage('')
    }
  }

  const formatDate = (value?: string) => {
    return formatDateTime(value)
  }

  const formatDateRange = (start?: string, end?: string) => {
    if (!start && !end) return '–'
    return `${formatDateOnly(start)} – ${end ? formatDateOnly(end) : 'по наст. время'}`
  }

  const getGradeList = (value?: TutorProfileDto['grade']) =>
    Array.isArray(value) ? value : value ? [value] : []
  const getStageList = (value?: TutorProfileDto['stage']) =>
    Array.isArray(value) ? value : value ? [value] : []
  const toApiDate = (value?: string) => {
    if (!value) return value
    if (/^\d{2}\.\d{2}\.\d{4}$/.test(value)) return value
    if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      const [year, month, day] = value.split('-')
      return `${day}.${month}.${year}`
    }
    return value
  }

  const toInputDate = (value?: string) => {
    if (!value) return ''
    if (/^\d{4}-\d{2}-\d{2}$/.test(value)) return value
    if (/^\d{2}\.\d{2}\.\d{4}$/.test(value)) {
      const [day, month, year] = value.split('.')
      return `${year}-${month}-${day}`
    }
    return ''
  }

  const formatLocation = (loc?: TutorProfileDto['location']) => {
    if (!loc) return '–'
    if (typeof loc === 'string') return loc
    const parts = [loc.city, loc.region, loc.country].filter(Boolean)
    return parts.length > 0 ? parts.join(', ') : '–'
  }

  useEffect(() => {
    setActorType(actorType)
    clearError()
    setIsEditing(false)
    setRating(null)
    setTutorExperiences([])
    setTutorCredentials([])
    setTutorSubjects([])
    if (actorType === 'STUDENT') {
      getMyStudentProfile()
        .then(async (data) => {
          setStudentProfile(data)
          setEditStudent({
            display_name: data.display_name,
            avatar_url: data.avatar_url,
            phone: data.phone,
            bio: data.bio,
            birth_date: data.birth_date,
            gender: data.gender,
          })
          if (data.id) {
            try {
              const url = await getStudentAvatarUrl(data.id)
              setStudentAvatarUrl(url)
            } catch {
              setStudentAvatarUrl(null)
            }
          }
        })
        .catch((err) => {
          setStudentProfile(null)
          handleError(err)
        })
    } else {
      getMyTutorProfile()
        .then(async (data) => {
          setTutorProfile(data)
          setEditTutor({
            display_name: data.display_name,
            visible: data.visible ?? true,
            avatar_url: data.avatar_url,
            birth_date: data.birth_date,
            gender: data.gender,
            experience_years: data.experience_years,
            bio: data.bio,
            hourly_rate: data.hourly_rate,
            location: data.location,
            languages: data.languages,
            grade: data.grade,
            stage: data.stage,
          })
          if (data.id) {
            try {
              const url = await getTutorAvatarUrl(data.id)
              setTutorAvatarUrl(url)
            } catch {
              setTutorAvatarUrl(null)
            }
          }
        })
        .catch((err) => {
          setTutorProfile(null)
          handleError(err)
        })
    }
  }, [actorType])

  useEffect(() => {
    if (activeTab !== 'materials') return
    clearError()
    if (actorType === 'TUTOR') {
      if (!tutorProfile?.id) return
      getTutorMaterials(tutorProfile.id)
        .then((data) => setMaterials(data.content || []))
        .catch(handleError)
      return
    }
    getMyMaterials(actorType)
      .then((data) => setMaterials(data.content || []))
      .catch(handleError)
  }, [activeTab, actorType, tutorProfile?.id])

  useEffect(() => {
    if (activeTab !== 'schedule' || actorType !== 'STUDENT') return
    void getMyStudentReminders(0, 50)
      .then((items) => setReminders(items))
      .catch(() => setReminders([]))
  }, [activeTab, actorType])

  useEffect(() => {
    if (actorType !== 'STUDENT' || !studentProfile?.id) return
    getMyPreferences(studentProfile.id)
      .then((prefs) => {
        setStudentPreferences(prefs)
        setPreferencesForm({
          min_price: prefs.min_price != null ? String(prefs.min_price) : '',
          max_price: prefs.max_price != null ? String(prefs.max_price) : '',
        })
      })
      .catch(() => setStudentPreferences(null))
  }, [actorType, studentProfile?.id])

  useEffect(() => {
    if (actorType !== 'TUTOR' || !tutorProfile?.id) return
    clearError()
    getTutorRating(tutorProfile.id)
      .then((data) => setRating({ avgRating: data.avgRating, reviewsCount: data.reviewsCount }))
      .catch(() => setRating(null))
    getTutorReviews(tutorProfile.id, 0, 5)
      .then((data) => setRecentReviews(data.content || []))
      .catch(() => setRecentReviews([]))
    getTutorExperiencesPage(tutorProfile.id, { page: 0, size: 50 })
      .then((data) => setTutorExperiences(data.content || []))
      .catch(handleError)
    getTutorCredentialsPage(tutorProfile.id, { page: 0, size: 50 })
      .then((data) => setTutorCredentials(data.content || []))
      .catch(handleError)
    getTutorSubjectsPage({ page: 0, size: 100 })
      .then((data) => {
        const filtered = (data.content || []).filter((s) => s.tutor_id === tutorProfile.id)
        setTutorSubjects(filtered)
      })
      .catch(handleError)
    getSubjectsPage({ page: 0, size: 200 })
      .then((data) => setSubjects(data.content || []))
      .catch(() => setSubjects([]))
  }, [actorType, tutorProfile?.id])

  const subjectNameById = useMemo(() => {
    const map = new Map<string, SubjectDto>()
    subjects.forEach((s) => map.set(s.id, s))
    return map
  }, [subjects])

  const handleSaveProfile = async () => {
    try {
      if (actorType === 'STUDENT' && studentProfile?.id) {
        const updated = await updateStudent(studentProfile.id, editStudent, studentPhotoFile ?? undefined)
        setStudentProfile(updated)
        setStudentPhotoFile(null)
        setStudentPhotoPreview(null)
        if (updated.id) {
          try {
            const url = await getStudentAvatarUrl(updated.id)
            setStudentAvatarUrl(url)
          } catch {
            setStudentAvatarUrl(null)
          }
        }
        setIsEditing(false)
        setMessage('Профиль студента обновлен')
        setError('')
        return
      }
      if (actorType === 'TUTOR' && tutorProfile?.id) {
        const updated = await updateTutorProfile(tutorProfile.id, editTutor, tutorPhotoFile ?? undefined)
        setTutorProfile(updated)
        setTutorPhotoFile(null)
        setTutorPhotoPreview(null)
        if (updated.id) {
          try {
            const url = await getTutorAvatarUrl(updated.id)
            setTutorAvatarUrl(url)
          } catch {
            setTutorAvatarUrl(null)
          }
        }
        setIsEditing(false)
        setMessage('Профиль преподавателя обновлен')
        setError('')
        return
      }
    } catch (err) {
      setError('Не удалось сохранить профиль')
      setMessage('')
    }
  }

  const handleCreateProfile = () => {
    navigate(`/profile/create?actor=${actorType}`)
  }

  const handleActorSwitch = (nextActor: ActorType) => {
    if (nextActor === actorType) return
    setPendingActorType(nextActor)
    setIsActorSwitchConfirmOpen(true)
  }

  const handleUploadMaterialFile = async (file: File) => {
    try {
      setMaterialFormError(null)
      setUploadState({ fileName: file.name, progress: 0, uploading: true, verified: false })
      const init = await initMaterialAttachment({
        filename: file.name,
        content_type: file.type || 'application/octet-stream',
        size: file.size,
      })
      await uploadFileToUrl(init.upload_url, file, (progress) => {
        setUploadState((prev) =>
          prev
            ? { ...prev, progress, uploading: true, verified: false, attachmentId: init.attachment_id }
            : prev,
        )
      })
      await completeMaterialAttachment({ attachment_id: init.attachment_id, size: file.size })
      setUploadState({
        fileName: file.name,
        progress: 100,
        attachmentId: init.attachment_id,
        uploading: false,
        verified: true,
      })
      setMessage('Файл загружен и подтвержден. Теперь можно создать материал.')
      setError('')
    } catch (err) {
      setUploadState(null)
      const message = err instanceof Error ? err.message : 'Ошибка загрузки файла'
      setMaterialFormError(message)
      setError(message)
      setMessage('')
    }
  }

  const handleCreateMaterial = async () => {
    if (!uploadState?.attachmentId || !uploadState.verified) return
    if (!newMaterial.title.trim()) {
      setMaterialFormError('Укажите заголовок материала')
      setError('Укажите заголовок материала')
      return
    }
    try {
      setMaterialFormError(null)
      const created = await createMaterial({
        attachment_id: uploadState.attachmentId,
        title: newMaterial.title.trim(),
        description: newMaterial.description.trim(),
        visibility: newMaterial.visibility,
        metadata: {},
      })
      const recipients = selectedRecipients.map((item) => item.studentId)
      if (recipients.length > 0) {
        await assignMaterialRecipients({ material_id: created.id, recipient_ids: recipients })
      }
      const data =
        actorType === 'TUTOR' && tutorProfile?.id
          ? await getTutorMaterials(tutorProfile.id)
          : await getMyMaterials(actorType)
      setMaterials(data.content || [])
      setUploadState(null)
      setSelectedRecipients([])
      setRecipientSearchResults([])
      setRecipientQuery('')
      setNewMaterial({ title: '', description: '', visibility: 'PRIVATE', recipients: '' })
      setShowCreateMaterialModal(false)
      setMessage('Материал успешно создан')
      setError('')
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Не удалось создать материал'
      setMaterialFormError(message)
      setError(message)
      setMessage('')
    }
  }

  const searchRecipientByEmail = async () => {
    if (!recipientQuery.trim()) return
    try {
      setIsSearchingRecipients(true)
      setMaterialFormError(null)
      const users = await searchStudentsByName(recipientQuery.trim(), 0, 10)
      const mapped = (users.content || []).map((item) => ({
        studentId: item.student_id,
        displayName: item.display_name,
        avatarUrl: item.avatar_url,
      }))
      setRecipientSearchResults(mapped)
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Не удалось найти студента'
      setMaterialFormError(message)
      setError(message)
    } finally {
      setIsSearchingRecipients(false)
    }
  }

  const addRecipient = (candidate: { studentId: string; displayName?: string; avatarUrl?: string }) => {
    const studentId = candidate.studentId
    setSelectedRecipients((prev) => {
      if (prev.some((item) => item.studentId === studentId)) return prev
      return [...prev, { studentId, displayName: candidate.displayName, avatarUrl: candidate.avatarUrl }]
    })
  }

  const addEditRecipient = (candidate: { studentId: string; displayName?: string; avatarUrl?: string }) => {
    const studentId = candidate.studentId
    setEditSelectedRecipients((prev) => {
      if (prev.some((item) => item.studentId === studentId)) return prev
      return [...prev, { studentId, displayName: candidate.displayName, avatarUrl: candidate.avatarUrl }]
    })
  }

  const searchEditRecipients = async () => {
    if (!editRecipientQuery.trim()) return
    try {
      setIsSearchingRecipients(true)
      const users = await searchStudentsByName(editRecipientQuery.trim(), 0, 10)
      const mapped = (users.content || []).map((item) => ({
        studentId: item.student_id,
        displayName: item.display_name,
        avatarUrl: item.avatar_url,
      }))
      setEditRecipientSearchResults(mapped)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось найти студента')
    } finally {
      setIsSearchingRecipients(false)
    }
  }

  const loadMaterialRecipients = async (materialId: string) => {
    try {
      const list = await getMaterialRecipients(materialId)
      setMaterialRecipients(list)
      const ids = Array.from(new Set((Array.isArray(list) ? list : []).map((item) => item.recipient_id)))
      const entries = await Promise.all(
        ids.map(async (recipientId) => {
          try {
            const slim = await getStudentSlimById(recipientId)
            return [recipientId, { displayName: slim.display_name, avatarUrl: slim.avatar_url }] as const
          } catch {
            return [recipientId, {}] as const
          }
        }),
      )
      setMaterialRecipientNames(Object.fromEntries(entries))
    } catch {
      setMaterialRecipients([])
      setMaterialRecipientNames({})
    }
  }

  const revokeRecipientAccess = async (materialId: string, recipientId: string) => {
    try {
      await removeMaterialRecipients({ material_id: materialId, recipient_ids: [recipientId] })
      setMaterialRecipients((prev) => prev.filter((item) => item.recipient_id !== recipientId))
      setMessage('Доступ удален')
      setError('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось удалить доступ')
    }
  }

  const openMaterialContent = async (material: MaterialDto) => {
    const actorHeader = actorType === 'TUTOR' ? 'TUTOR' : 'STUDENT'
    try {
      const { downloadMaterial } = await import('@/modules/material/api/materialApi')
      await downloadMaterial(material.id, actorHeader)
    } catch (openError) {
      console.error('open material error', openError)
      setError(openError instanceof Error ? openError.message : 'Не удалось скачать материал')
    }
  }

  const handleDeleteMaterial = async (materialId: string) => {
    try {
      await deleteMaterial(materialId)
      setMaterials((prev) => prev.filter((item) => item.id !== materialId))
      if (editingMaterial?.id === materialId) {
        setEditingMaterial(null)
      }
      setMessage('Материал удален')
      setError('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось удалить материал')
    }
  }

  const saveExperience = async (experience: TutorExperienceDto) => {
    try {
      setExperienceError(null)
      const payload = {
        ...experience,
        start_date: toApiDate(experience.start_date),
        end_date: toApiDate(experience.end_date),
      }
      if (experience.id) {
        await updateTutorExperience(experience.id, payload)
      } else {
        const created = await createTutorExperience(payload)
        setTutorExperiences((prev) => prev.map((item) => (item.id ? item : created)))
      }
      setMessage('Опыт обновлен')
      setError('')
    } catch (err) {
      setExperienceError(err instanceof Error ? err.message : 'Не удалось сохранить опыт')
      setError(err instanceof Error ? err.message : 'Не удалось сохранить опыт')
    }
  }

  const getCredentialKey = (credential: TutorCredentialDto, indexHint?: number) =>
    credential.id || `draft-${credential.tutor_id || 'x'}-${indexHint ?? 0}`

  const uploadCredentialAttachment = async (credential: TutorCredentialDto, file: File, indexHint?: number) => {
    const key = getCredentialKey(credential, indexHint)
    setCredentialUploadState((prev) => ({ ...prev, [key]: { uploading: true, progress: 0, verified: false } }))
    try {
      const init = await initTutorCredentialAttachment({
        filename: file.name,
        content_type: file.type || 'application/octet-stream',
        size: file.size,
      })
      await uploadFileToUrl(init.upload_url, file, (progress) => {
        setCredentialUploadState((prev) => ({ ...prev, [key]: { uploading: true, progress, verified: false } }))
      })
      const complete = await completeTutorCredentialAttachment({ attachment_id: init.attachment_id, size: file.size })
      setTutorCredentials((prev) =>
        prev.map((item) =>
          item === credential ? { ...item, attachment_id: complete.attachment_id || init.attachment_id } : item,
        ),
      )
      setCredentialUploadState((prev) => ({ ...prev, [key]: { uploading: false, progress: 100, verified: true } }))
      setMessage('Файл сертификата загружен')
      setError('')
    } catch (err) {
      setCredentialUploadState((prev) => ({ ...prev, [key]: { uploading: false, progress: 0, verified: false } }))
      throw err
    }
  }

  const saveCredential = async (credential: TutorCredentialDto) => {
    try {
      setCredentialError(null)
      if (!credential.type?.trim()) {
        setCredentialError('Укажите тип документа')
        setError('Укажите тип документа')
        return
      }
      if (!credential.attachment_id) {
        setCredentialError('Сначала загрузите файл сертификата')
        setError('Сначала загрузите файл сертификата')
        return
      }
      if (credential.id) {
        await updateTutorCredential(credential.id, {
          type: credential.type,
          attachment_id: credential.attachment_id,
        })
      } else {
        const created = await createTutorCredential({
          type: credential.type,
          attachment_id: credential.attachment_id,
        })
        setTutorCredentials((prev) => prev.map((item) => (item === credential ? created : item)))
      }
      setMessage('Документ обновлен')
      setError('')
    } catch (err) {
      setCredentialError(err instanceof Error ? err.message : 'Не удалось сохранить документ')
      setError(err instanceof Error ? err.message : 'Не удалось сохранить документ')
    }
  }

  const activeProfileName =
    actorType === 'STUDENT'
      ? studentProfile?.display_name || user?.email || 'Студент'
      : tutorProfile?.display_name || user?.email || 'Преподаватель'

  const activeAvatar =
    actorType === 'STUDENT'
      ? (studentPhotoPreview || studentAvatarUrl || studentProfile?.avatar_url)
      : (tutorPhotoPreview || tutorAvatarUrl || tutorProfile?.avatar_url)

  useEffect(() => {
    setActiveAvatarFailed(false)
  }, [activeAvatar, actorType])

  return (
    <div className="container mx-auto px-4 py-6 max-w-6xl">
      <div className="mb-6">
        <h1 className="text-3xl font-semibold text-gray-900">Личный кабинет</h1>
        <p className="text-gray-500 mt-1">Профиль, материалы и настройки</p>
      </div>

      {message && (
        <div className="mb-4 p-3 bg-green-100 text-green-700 rounded">
          {message}
        </div>
      )}

      {error && (
        <div className="mb-4 p-3 bg-red-100 text-red-700 rounded">
          {error}
        </div>
      )}

      {profileError && (
        <div className="mb-4 bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded">
          {profileError}
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-[260px_1fr] gap-6">
        <aside className="space-y-4">
          <div className="bg-white border border-gray-200 rounded-2xl p-5">
            <div className="flex items-center gap-3">
              <div className="h-14 w-14 rounded-full bg-gray-100 overflow-hidden flex items-center justify-center text-gray-500">
                {activeAvatar ? (
                  !activeAvatarFailed ? (
                    <img
                      src={activeAvatar}
                      alt=""
                      className="h-full w-full object-cover"
                      onError={() => setActiveAvatarFailed(true)}
                    />
                  ) : (
                    <span className="text-lg font-semibold">{activeProfileName?.charAt(0).toUpperCase()}</span>
                  )
                ) : (
                  <span className="text-lg font-semibold">{activeProfileName?.charAt(0).toUpperCase()}</span>
                )}
              </div>
              <div className="min-w-0">
                <div className="font-semibold text-gray-900 truncate">{activeProfileName}</div>
                <div className="text-sm text-gray-500 truncate">{user?.email}</div>
              </div>
            </div>
            <div className="mt-4 inline-flex rounded-full bg-gray-100 p-1 w-fit">
              <button
                onClick={() => handleActorSwitch('STUDENT')}
                className={`px-3 py-1.5 rounded-full text-xs transition ${
                  actorType === 'STUDENT' ? 'bg-white text-gray-900 shadow' : 'text-gray-600'
                }`}
              >
                Студент
              </button>
              <button
                onClick={() => handleActorSwitch('TUTOR')}
                className={`px-3 py-1.5 rounded-full text-xs transition ${
                  actorType === 'TUTOR' ? 'bg-white text-gray-900 shadow' : 'text-gray-600'
                }`}
              >
                Преподаватель
              </button>
            </div>
          </div>

          <div className="bg-white border border-gray-200 rounded-2xl p-3">
            {(
              [
                'profile',
                'materials',
                'schedule',
                ...(actorType === 'STUDENT' ? (['preferences'] as const) : []),
                'confidentiality',
                'support',
              ] as const
            ).map((tab) => (
              <button
                key={tab}
                onClick={() => setActiveTab(tab)}
                className={`w-full text-left px-4 py-2 rounded-xl text-sm transition ${
                  activeTab === tab
                    ? 'bg-blue-50 text-blue-700'
                    : 'text-gray-700 hover:bg-gray-50'
                }`}
              >
                {tab === 'profile'
                  ? 'Профиль'
                  : tab === 'materials'
                    ? 'Материалы'
                    : tab === 'schedule'
                      ? 'Расписание'
                      : tab === 'preferences'
                        ? 'Предпочтения'
                        : tab === 'confidentiality'
                          ? 'Конфиденциальность'
                          : 'Поддержка'}
              </button>
            ))}
          </div>

          <div className="bg-white border border-gray-200 rounded-2xl p-4">
            <div className="text-xs uppercase tracking-wide text-gray-400">Аккаунт</div>
            <div className="text-sm text-gray-700 mt-2">Создан: {formatDate(user?.created_at)}</div>
            <div className="text-sm text-gray-700 mt-1">Последний вход: {formatDate(user?.last_login)}</div>
          </div>
        </aside>

        <section className="space-y-6">
          {activeTab === 'profile' && (
            <>
              <div className="bg-white border border-gray-200 rounded-2xl p-6">
                <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
                  <h2 className="text-xl font-semibold">
                    {actorType === 'STUDENT' ? 'Профиль студента' : 'Профиль преподавателя'}
                  </h2>
                  <div className="flex gap-2">
                    <button
                      onClick={() => setIsEditing((v) => !v)}
                      className="px-4 py-2 text-sm rounded-lg border border-gray-200 hover:bg-gray-50"
                    >
                      {isEditing ? 'Отменить' : 'Редактировать'}
                    </button>
                    {isEditing && (
                      <button
                        onClick={handleSaveProfile}
                        className="px-4 py-2 text-sm rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                      >
                        Сохранить
                      </button>
                    )}
                  </div>
                </div>

                {actorType === 'STUDENT' && !studentProfile && (
                  <div className="mt-4 text-sm text-gray-600 flex flex-wrap items-center gap-2">
                    <span>Профиль студента не найден. Можно создать его на отдельной странице.</span>
                    <button
                      type="button"
                      onClick={handleCreateProfile}
                      className="px-3 py-1.5 rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                    >
                      Создать профиль
                    </button>
                  </div>
                )}
                {actorType === 'TUTOR' && !tutorProfile && (
                  <div className="mt-4 text-sm text-gray-600 flex flex-wrap items-center gap-2">
                    <span>Профиль преподавателя не найден. Можно создать его на отдельной странице.</span>
                    <button
                      type="button"
                      onClick={handleCreateProfile}
                      className="px-3 py-1.5 rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                    >
                      Создать профиль
                    </button>
                  </div>
                )}

                {actorType === 'STUDENT' && (
                  !studentProfile ? (
                    <div className="mt-2 text-sm text-gray-500">Для создания профиля используйте кнопку выше.</div>
                  ) : (
                  <div className="mt-6 grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div className="md:col-span-2">
                      <p className="text-sm text-gray-500">Аватар</p>
                      <div className="mt-1 flex items-center gap-3">
                        <div className="h-12 w-12 rounded-full bg-gray-100 overflow-hidden flex items-center justify-center text-gray-500">
                          {(studentPhotoPreview || studentAvatarUrl || studentProfile?.avatar_url) && !studentAvatarFailed ? (
                            <img
                              src={studentPhotoPreview || studentAvatarUrl || studentProfile?.avatar_url}
                              alt=""
                              className="h-full w-full object-cover"
                              onError={() => setStudentAvatarFailed(true)}
                            />
                          ) : (
                            <span className="font-semibold">{(studentProfile?.display_name || user?.email || 'С').charAt(0).toUpperCase()}</span>
                          )}
                        </div>
                        {isEditing && (
                          <label className="px-3 py-1.5 rounded-lg border border-gray-200 hover:bg-gray-50 cursor-pointer text-sm">
                            Выбрать фото
                            <input
                              type="file"
                              accept="image/*"
                              className="hidden"
                              onChange={(event) => {
                                const file = event.target.files?.[0]
                                if (!file) return
                                setStudentPhotoFile(file)
                                setStudentPhotoPreview(URL.createObjectURL(file))
                                setStudentAvatarFailed(false)
                                event.currentTarget.value = ''
                              }}
                            />
                          </label>
                        )}
                      </div>
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Имя</p>
                      {isEditing || !studentProfile ? (
                        <input
                          value={editStudent.display_name ?? ''}
                          onChange={(e) => setEditStudent((s) => ({ ...s, display_name: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="Введите имя"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{studentProfile.display_name || '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Телефон</p>
                      {isEditing || !studentProfile ? (
                        <input
                          value={editStudent.phone ?? ''}
                          onChange={(e) => setEditStudent((s) => ({ ...s, phone: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="+7..."
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{studentProfile.phone || '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Дата рождения</p>
                      {isEditing || !studentProfile ? (
                        <input
                          value={editStudent.birth_date ?? ''}
                          onChange={(e) => setEditStudent((s) => ({ ...s, birth_date: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="YYYY-MM-DD"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{formatDate(studentProfile.birth_date)}</p>
                      )}
                    </div>
                    <div className="md:col-span-2">
                      <p className="text-sm text-gray-500">О себе</p>
                      {isEditing || !studentProfile ? (
                        <textarea
                          value={editStudent.bio ?? ''}
                          onChange={(e) => setEditStudent((s) => ({ ...s, bio: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg min-h-[90px]"
                          placeholder="Коротко о себе"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{studentProfile.bio || '–'}</p>
                      )}
                    </div>
                    <div className="md:col-span-2 text-xs text-gray-500">
                      Student ID: {studentProfile.id}
                    </div>
                  </div>
                  )
                )}

                {actorType === 'TUTOR' && (
                  !tutorProfile ? (
                    <div className="mt-2 text-sm text-gray-500">Для создания профиля используйте кнопку выше.</div>
                  ) : (
                  <div className="mt-6 grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div className="md:col-span-2">
                      <p className="text-sm text-gray-500">Аватар</p>
                      <div className="mt-1 flex items-center gap-3">
                        <div className="h-12 w-12 rounded-full bg-gray-100 overflow-hidden flex items-center justify-center text-gray-500">
                          {(tutorPhotoPreview || tutorAvatarUrl || tutorProfile?.avatar_url) && !tutorAvatarFailed ? (
                            <img
                              src={tutorPhotoPreview || tutorAvatarUrl || tutorProfile?.avatar_url}
                              alt=""
                              className="h-full w-full object-cover"
                              onError={() => setTutorAvatarFailed(true)}
                            />
                          ) : (
                            <span className="font-semibold">{(tutorProfile?.display_name || user?.email || 'П').charAt(0).toUpperCase()}</span>
                          )}
                        </div>
                        <span className="text-xs text-gray-500">Изображение из профиля</span>
                      </div>
                      {isEditing || !tutorProfile ? (
                        <label className="mt-1 inline-flex px-3 py-2 rounded-lg border border-gray-200 hover:bg-gray-50 cursor-pointer text-sm">
                          Выбрать фото
                          <input
                            type="file"
                            accept="image/*"
                            className="hidden"
                            onChange={(event) => {
                              const file = event.target.files?.[0]
                              if (!file) return
                              setTutorPhotoFile(file)
                              setTutorPhotoPreview(URL.createObjectURL(file))
                              setTutorAvatarFailed(false)
                              event.currentTarget.value = ''
                            }}
                          />
                        </label>
                      ) : (
                        <p className="font-medium text-gray-900">{tutorProfile.avatar_url ? 'Фото загружено' : '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Имя</p>
                      {isEditing || !tutorProfile ? (
                        <input
                          value={editTutor.display_name ?? ''}
                          onChange={(e) => setEditTutor((s) => ({ ...s, display_name: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="Введите имя"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{tutorProfile.display_name || '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Дата рождения</p>
                      {isEditing || !tutorProfile ? (
                        <input
                          value={editTutor.birth_date ?? ''}
                          onChange={(e) => setEditTutor((s) => ({ ...s, birth_date: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="YYYY-MM-DD"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{formatDate(tutorProfile.birth_date)}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Стаж опыта</p>
                      {isEditing || !tutorProfile ? (
                        <input
                          value={editTutor.experience_years ?? ''}
                          onChange={(e) =>
                            setEditTutor((s) => ({
                              ...s,
                              experience_years: e.target.value === '' ? undefined : Number(e.target.value),
                            }))
                          }
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="Лет"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{tutorProfile.experience_years ?? '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Стоимость часа</p>
                      {isEditing || !tutorProfile ? (
                        <input
                          value={editTutor.hourly_rate ?? ''}
                          onChange={(e) =>
                            setEditTutor((s) => ({
                              ...s,
                              hourly_rate: e.target.value === '' ? undefined : Number(e.target.value),
                            }))
                          }
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="₽/час"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{tutorProfile.hourly_rate ?? '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Категория аудитории</p>
                      {isEditing || !tutorProfile ? (
                        <div className="mt-1 space-y-1">
                          {(['SCHOOL', 'UNIVERSITY'] as TutorGrade[]).map((value) => {
                            const selected = getGradeList(editTutor.grade).includes(value)
                            return (
                              <label key={value} className="flex items-center gap-2 text-sm">
                                <input
                                  type="checkbox"
                                  checked={selected}
                                  onChange={() => {
                                    const prev = getGradeList(editTutor.grade)
                                    const next = selected ? prev.filter((item) => item !== value) : [...prev, value]
                                    setEditTutor((state) => ({ ...state, grade: next }))
                                  }}
                                />
                                {formatGrade(value)}
                              </label>
                            )
                          })}
                        </div>
                      ) : (
                        <p className="font-medium text-gray-900">{getGradeList(tutorProfile.grade).map(formatGrade).join(', ') || '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Этап обучения</p>
                      {isEditing || !tutorProfile ? (
                        <div className="mt-1 space-y-1">
                          {(['BEGINNER', 'MIDDLE', 'ADVANCED'] as TutorStage[]).map((value) => {
                            const selected = getStageList(editTutor.stage).includes(value)
                            return (
                              <label key={value} className="flex items-center gap-2 text-sm">
                                <input
                                  type="checkbox"
                                  checked={selected}
                                  onChange={() => {
                                    const prev = getStageList(editTutor.stage)
                                    const next = selected ? prev.filter((item) => item !== value) : [...prev, value]
                                    setEditTutor((state) => ({ ...state, stage: next }))
                                  }}
                                />
                                {formatStage(value)}
                              </label>
                            )
                          })}
                        </div>
                      ) : (
                        <p className="font-medium text-gray-900">{getStageList(tutorProfile.stage).map(formatStage).join(', ') || '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Пол</p>
                      {isEditing || !tutorProfile ? (
                        <input
                          value={editTutor.gender ?? ''}
                          onChange={(e) => setEditTutor((s) => ({ ...s, gender: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="М/Ж"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{tutorProfile.gender || '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Локация</p>
                      {isEditing || !tutorProfile ? (
                        <input
                          value={typeof editTutor.location === 'string' ? editTutor.location : ''}
                          onChange={(e) => setEditTutor((s) => ({ ...s, location: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg"
                          placeholder="Город, регион"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{formatLocation(tutorProfile.location)}</p>
                      )}
                    </div>
                    <div className="md:col-span-2">
                      <p className="text-sm text-gray-500">Биография</p>
                      {isEditing || !tutorProfile ? (
                        <textarea
                          value={editTutor.bio ?? ''}
                          onChange={(e) => setEditTutor((s) => ({ ...s, bio: e.target.value }))}
                          className="mt-1 w-full px-3 py-2 border border-gray-200 rounded-lg min-h-[100px]"
                          placeholder="Расскажите о себе"
                        />
                      ) : (
                        <p className="font-medium text-gray-900">{tutorProfile.bio || '–'}</p>
                      )}
                    </div>
                    <div>
                      <p className="text-sm text-gray-500">Видимость профиля</p>
                      {isEditing || !tutorProfile ? (
                        <label className="flex items-center gap-2 mt-1">
                          <input
                            type="checkbox"
                            checked={editTutor.visible ?? tutorProfile?.visible ?? true}
                            onChange={(e) => setEditTutor((s) => ({ ...s, visible: e.target.checked }))}
                            className="rounded"
                          />
                          <span className="text-sm">Профиль виден</span>
                        </label>
                      ) : (
                        <p className="font-medium text-gray-900">{tutorProfile.visible !== false ? 'Видимый' : 'Скрытый'}</p>
                      )}
                    </div>
                    <div className="md:col-span-2">
                      <div className="grid grid-cols-2 md:grid-cols-4 gap-3 mt-2">
                        <div className="border border-gray-200 rounded-xl p-3">
                          <div className="text-xs text-gray-500">Просмотры</div>
                          <div className="text-lg font-semibold text-gray-900">{tutorProfile?.views ?? '–'}</div>
                        </div>
                        <div className="border border-gray-200 rounded-xl p-3">
                          <div className="text-xs text-gray-500">Консультации</div>
                          <div className="text-lg font-semibold text-gray-900">{tutorProfile?.orders_count ?? '–'}</div>
                        </div>
                        <div className="border border-gray-200 rounded-xl p-3">
                          <div className="text-xs text-gray-500">Рейтинг</div>
                          <div className="text-lg font-semibold text-gray-900">
                            {rating?.avgRating != null ? rating.avgRating.toFixed(1) : '–'}
                          </div>
                        </div>
                        <div className="border border-gray-200 rounded-xl p-3">
                          <div className="text-xs text-gray-500">Отзывов</div>
                          <div className="text-lg font-semibold text-gray-900">{rating?.reviewsCount ?? '–'}</div>
                        </div>
                      </div>
                    </div>
                    <div className="md:col-span-2 text-xs text-gray-500">
                      Tutor ID: {tutorProfile.id}
                    </div>
                  </div>
                  )
                )}
              </div>

              {actorType === 'TUTOR' && tutorProfile && (
                <>
                  <div className="bg-white border border-gray-200 rounded-2xl p-6">
                    <div className="flex items-center justify-between mb-3">
                      <h3 className="text-lg font-semibold">Опыт работы</h3>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setIsExperienceEditing((value) => !value)}
                          className="px-3 py-1.5 rounded-lg border border-gray-200 text-sm hover:bg-gray-50"
                        >
                          {isExperienceEditing ? 'Отменить' : 'Редактировать'}
                        </button>
                      {isExperienceEditing && (
                        <button
                          type="button"
                          onClick={() =>
                            setTutorExperiences((prev) => [
                              {
                                id: '',
                                tutor_id: tutorProfile.id,
                                position: '',
                                organization: '',
                                start_date: '',
                                end_date: '',
                                description: '',
                                orderIndex: 0,
                              },
                              ...prev,
                            ])
                          }
                          className="px-3 py-1.5 rounded-lg border border-gray-200 text-sm hover:bg-gray-50"
                        >
                          Добавить опыт
                        </button>
                      )}
                      </div>
                    </div>
                    {tutorExperiences.length === 0 ? (
                      <p className="text-gray-500">Опыт работы не добавлен.</p>
                    ) : (
                      <div className="space-y-3">
                        {(showAllExperiences ? tutorExperiences : tutorExperiences.slice(0, 4)).map((exp, index) => (
                          <div key={exp.id || `exp-${index}`} className="border border-gray-200 rounded-xl p-4">
                            {isExperienceEditing ? (
                              <div className="space-y-2">
                                <input
                                  value={exp.position || ''}
                                  onChange={(e) =>
                                    setTutorExperiences((prev) =>
                                      prev.map((item) =>
                                        item === exp ? { ...item, position: e.target.value } : item,
                                      ),
                                    )
                                  }
                                  className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm"
                                  placeholder="Должность"
                                />
                                <input
                                  value={exp.organization || ''}
                                  onChange={(e) =>
                                    setTutorExperiences((prev) =>
                                      prev.map((item) =>
                                        item === exp ? { ...item, organization: e.target.value } : item,
                                      ),
                                    )
                                  }
                                  className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm"
                                  placeholder="Организация"
                                />
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-2">
                                  <input
                                    type="date"
                                    value={toInputDate(exp.start_date)}
                                    onChange={(e) =>
                                      setTutorExperiences((prev) =>
                                        prev.map((item) =>
                                          item === exp ? { ...item, start_date: e.target.value } : item,
                                        ),
                                      )
                                    }
                                    className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm"
                                  />
                                  <input
                                    type="date"
                                    value={toInputDate(exp.end_date)}
                                    onChange={(e) =>
                                      setTutorExperiences((prev) =>
                                        prev.map((item) =>
                                          item === exp ? { ...item, end_date: e.target.value } : item,
                                        ),
                                      )
                                    }
                                    className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm"
                                  />
                                </div>
                                <textarea
                                  value={exp.description || ''}
                                  onChange={(e) =>
                                    setTutorExperiences((prev) =>
                                      prev.map((item) =>
                                        item === exp ? { ...item, description: e.target.value } : item,
                                      ),
                                    )
                                  }
                                  className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm min-h-[80px]"
                                  placeholder="Описание"
                                />
                                <button
                                  type="button"
                                  onClick={() => void saveExperience(exp)}
                                  className="px-3 py-1.5 text-xs rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                                >
                                  Сохранить опыт
                                </button>
                                {exp.id && (
                                  <button
                                    type="button"
                                    onClick={async () => {
                                      try {
                                        await deleteTutorExperience(exp.id)
                                        setTutorExperiences((prev) => prev.filter((item) => item.id !== exp.id))
                                      } catch (err) {
                                        setExperienceError(err instanceof Error ? err.message : 'Не удалось удалить опыт')
                                        setError(err instanceof Error ? err.message : 'Не удалось удалить опыт')
                                      }
                                    }}
                                    className="px-3 py-1.5 text-xs rounded-lg border border-red-200 text-red-700 hover:bg-red-50"
                                  >
                                    Удалить
                                  </button>
                                )}
                                {!exp.id && (
                                  <button
                                    type="button"
                                    onClick={() =>
                                      setTutorExperiences((prev) => prev.filter((item) => item !== exp))
                                    }
                                    className="px-3 py-1.5 text-xs rounded-lg border border-red-200 text-red-700 hover:bg-red-50"
                                  >
                                    Удалить
                                  </button>
                                )}
                              </div>
                            ) : (
                              <>
                                <div className="font-medium text-gray-900">{exp.position || '–'}</div>
                                <div className="text-sm text-gray-500">{exp.organization || '–'}</div>
                                <div className="text-sm text-gray-500 mt-1">
                                  {formatDateRange(exp.start_date, exp.end_date)}
                                </div>
                                {exp.description && (
                                  <div className="text-sm text-gray-700 mt-2">{exp.description}</div>
                                )}
                              </>
                            )}
                          </div>
                        ))}
                      </div>
                    )}
                    {tutorExperiences.length > 4 && (
                      <button
                        type="button"
                        onClick={() => setShowAllExperiences((value) => !value)}
                        className="mt-3 px-3 py-1.5 text-sm rounded-lg border border-gray-200 hover:bg-gray-50"
                      >
                        {showAllExperiences ? 'Свернуть' : 'Показать все'}
                      </button>
                    )}
                  </div>

                  <div className="bg-white border border-gray-200 rounded-2xl p-6">
                    <div className="flex items-center justify-between mb-3">
                      <h3 className="text-lg font-semibold">Сертификаты</h3>
                      <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => setIsCredentialEditing((value) => !value)}
                        className="px-3 py-1.5 rounded-lg border border-gray-200 text-sm hover:bg-gray-50"
                      >
                        {isCredentialEditing ? 'Отменить' : 'Редактировать'}
                      </button>
                      {isCredentialEditing && (
                        <button
                          type="button"
                          onClick={() =>
                            setTutorCredentials((prev) => [
                              {
                                id: '',
                                tutor_id: tutorProfile.id,
                                type: '',
                                attachment_id: '',
                                uploaded_at: new Date().toISOString(),
                                verified: false,
                              },
                              ...prev,
                            ])
                          }
                          className="px-3 py-1.5 rounded-lg border border-gray-200 text-sm hover:bg-gray-50"
                        >
                          Добавить документ
                        </button>
                      )}
                      </div>
                    </div>
                    {tutorCredentials.length === 0 ? (
                      <p className="text-gray-500">Сертификаты не добавлены.</p>
                    ) : (
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                        {(showAllCredentials ? tutorCredentials : tutorCredentials.slice(0, 6)).map((c, index) => (
                          <div key={c.id || `cred-${index}`} className="border border-gray-200 rounded-xl p-4">
                            {isCredentialEditing ? (
                              <div className="space-y-2">
                                <input
                                  value={c.type || ''}
                                  onChange={(e) =>
                                    setTutorCredentials((prev) =>
                                      prev.map((item) =>
                                        item === c ? { ...item, type: e.target.value } : item,
                                      ),
                                    )
                                  }
                                  className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm"
                                  placeholder="Тип документа"
                                />
                                <div className="space-y-2">
                                  <label className="inline-flex items-center gap-2 px-3 py-2 border border-gray-200 rounded-lg text-sm cursor-pointer hover:bg-gray-50">
                                    <span>Загрузить файл</span>
                                    <input
                                      type="file"
                                      className="hidden"
                                      onChange={async (e) => {
                                        const file = e.target.files?.[0]
                                        if (!file) return
                                        try {
                                          await uploadCredentialAttachment(c, file, index)
                                        } catch (err) {
                                          setCredentialError(err instanceof Error ? err.message : 'Ошибка загрузки файла')
                                          setError(err instanceof Error ? err.message : 'Ошибка загрузки файла')
                                        } finally {
                                          e.currentTarget.value = ''
                                        }
                                      }}
                                    />
                                  </label>
                                  <div className="text-xs text-gray-500">
                                    {c.attachment_id ? `attachment_id: ${c.attachment_id}` : 'Файл не загружен'}
                                  </div>
                                  {(() => {
                                    const s = credentialUploadState[getCredentialKey(c, index)]
                                    if (!s) return null
                                    return (
                                      <div className="text-xs text-gray-500">
                                        {s.uploading ? `Загрузка: ${s.progress}%` : s.verified ? 'Файл подтвержден' : 'Файл не загружен'}
                                      </div>
                                    )
                                  })()}
                                </div>
                                <button
                                  type="button"
                                  onClick={() => void saveCredential(c)}
                                  className="px-3 py-1.5 text-xs rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                                >
                                  Сохранить документ
                                </button>
                                {c.id && (
                                  <button
                                    type="button"
                                    onClick={async () => {
                                      try {
                                        await deleteTutorCredential(c.id)
                                        setTutorCredentials((prev) => prev.filter((item) => item.id !== c.id))
                                      } catch (err) {
                                        setCredentialError(err instanceof Error ? err.message : 'Не удалось удалить документ')
                                        setError(err instanceof Error ? err.message : 'Не удалось удалить документ')
                                      }
                                    }}
                                    className="px-3 py-1.5 text-xs rounded-lg border border-red-200 text-red-700 hover:bg-red-50"
                                  >
                                    Удалить
                                  </button>
                                )}
                                {!c.id && (
                                  <button
                                    type="button"
                                    onClick={() =>
                                      setTutorCredentials((prev) => prev.filter((item) => item !== c))
                                    }
                                    className="px-3 py-1.5 text-xs rounded-lg border border-red-200 text-red-700 hover:bg-red-50"
                                  >
                                    Удалить
                                  </button>
                                )}
                              </div>
                            ) : (
                              <>
                                <div className="font-medium text-gray-900">{c.type || 'Сертификат'}</div>
                                <div className="text-xs text-gray-500 mt-1">
                                  Загружен: {formatDate(c.uploaded_at)}
                                </div>
                                {c.id && (
                                  <button
                                    type="button"
                                    onClick={async () => {
                                      try {
                                        const { downloadCredential } = await import('@/modules/tutor/api/tutorApi')
                                        await downloadCredential(c.id)
                                      } catch (err) {
                                        setError(err instanceof Error ? err.message : 'Не удалось скачать сертификат')
                                      }
                                    }}
                                    className="mt-2 text-xs text-blue-600 hover:underline"
                                  >
                                    Скачать
                                  </button>
                                )}
                              </>
                            )}
                          </div>
                        ))}
                      </div>
                    )}
                    {tutorCredentials.length > 6 && (
                      <button
                        type="button"
                        onClick={() => setShowAllCredentials((value) => !value)}
                        className="mt-3 px-3 py-1.5 text-sm rounded-lg border border-gray-200 hover:bg-gray-50"
                      >
                        {showAllCredentials ? 'Свернуть' : 'Показать все'}
                      </button>
                    )}
                  </div>

                  <div className="bg-white border border-gray-200 rounded-2xl p-6">
                    <div className="flex items-center justify-between mb-3">
                      <h3 className="text-lg font-semibold">Предметы</h3>
                      <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => setIsSubjectEditing((value) => !value)}
                        className="px-3 py-1.5 rounded-lg border border-gray-200 text-sm hover:bg-gray-50"
                      >
                        {isSubjectEditing ? 'Отменить' : 'Редактировать'}
                      </button>
                      {isSubjectEditing && (
                        <button
                          type="button"
                          onClick={() =>
                            setTutorSubjects((prev) => [
                              {
                                id: '',
                                tutor_id: tutorProfile.id,
                                subject_id: subjects[0]?.id || '',
                                level: '',
                                hourly_rate: 0,
                                note: '',
                                is_active: true,
                                created_at: '',
                                updated_at: '',
                              },
                              ...prev,
                            ])
                          }
                          className="px-3 py-1.5 rounded-lg border border-gray-200 text-sm hover:bg-gray-50"
                        >
                          Добавить предмет
                        </button>
                      )}
                      </div>
                    </div>
                    {tutorSubjects.length === 0 ? (
                      <p className="text-gray-500">Предметы не добавлены.</p>
                    ) : (
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                        {(showAllSubjects ? tutorSubjects : tutorSubjects.slice(0, 6)).map((s) => {
                          const subject = subjectNameById.get(s.subject_id)
                          return (
                            <div key={s.id} className="border border-gray-200 rounded-xl p-4">
                              {isSubjectEditing ? (
                                <div className="space-y-2">
                                  <select
                                    value={s.subject_id}
                                    onChange={(e) =>
                                      setTutorSubjects((prev) =>
                                        prev.map((item) =>
                                          item === s ? { ...item, subject_id: e.target.value } : item,
                                        ),
                                      )
                                    }
                                    className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm"
                                  >
                                    {subjects.map((subjectItem) => (
                                      <option key={subjectItem.id} value={subjectItem.id}>{subjectItem.name}</option>
                                    ))}
                                  </select>
                                  <input
                                    value={s.level || ''}
                                    onChange={(e) =>
                                      setTutorSubjects((prev) =>
                                        prev.map((item) =>
                                          item === s ? { ...item, level: e.target.value } : item,
                                        ),
                                      )
                                    }
                                    placeholder="Уровень"
                                    className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm"
                                  />
                                  <input
                                    type="number"
                                    min={0}
                                    value={s.hourly_rate ?? 0}
                                    onChange={(e) =>
                                      setTutorSubjects((prev) =>
                                        prev.map((item) =>
                                          item === s ? { ...item, hourly_rate: Number(e.target.value) } : item,
                                        ),
                                      )
                                    }
                                    placeholder="Цена"
                                    className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm"
                                  />
                                  <button
                                    type="button"
                                    onClick={async () => {
                                      try {
                                        if (s.id) {
                                          const updated = await updateTutorSubject(s.id, {
                                            subject_id: s.subject_id,
                                            level: s.level,
                                            hourly_rate: s.hourly_rate,
                                            note: s.note,
                                            is_active: s.is_active,
                                          })
                                          setTutorSubjects((prev) => prev.map((item) => (item === s ? updated : item)))
                                        } else {
                                          const created = await createTutorSubject({
                                            subject_id: s.subject_id,
                                            level: s.level,
                                            hourly_rate: s.hourly_rate,
                                            note: s.note,
                                            is_active: s.is_active,
                                          })
                                          setTutorSubjects((prev) => prev.map((item) => (item === s ? created : item)))
                                        }
                                      } catch (err) {
                                        setSubjectError(err instanceof Error ? err.message : 'Не удалось сохранить предмет')
                                        setError(err instanceof Error ? err.message : 'Не удалось сохранить предмет')
                                      }
                                    }}
                                    className="px-3 py-1.5 text-xs rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                                  >
                                    Сохранить предмет
                                  </button>
                                  {s.id && (
                                    <button
                                      type="button"
                                      onClick={async () => {
                                        try {
                                          await softDeleteTutorSubject(s.id)
                                          setTutorSubjects((prev) => prev.filter((item) => item.id !== s.id))
                                        } catch (err) {
                                          setSubjectError(err instanceof Error ? err.message : 'Не удалось удалить предмет')
                                          setError(err instanceof Error ? err.message : 'Не удалось удалить предмет')
                                        }
                                      }}
                                      className="px-3 py-1.5 text-xs rounded-lg border border-red-200 text-red-700 hover:bg-red-50"
                                    >
                                      Удалить
                                    </button>
                                  )}
                                  {!s.id && (
                                    <button
                                      type="button"
                                      onClick={() => setTutorSubjects((prev) => prev.filter((item) => item !== s))}
                                      className="px-3 py-1.5 text-xs rounded-lg border border-red-200 text-red-700 hover:bg-red-50"
                                    >
                                      Удалить
                                    </button>
                                  )}
                                </div>
                              ) : (
                                <>
                                  <div className="font-medium text-gray-900">
                                    {subject?.name || 'Предмет'}
                                  </div>
                                  <div className="text-sm text-gray-500 mt-1">
                                    Уровень: {s.level || '–'}
                                  </div>
                                  <div className="text-sm text-gray-500">
                                    Цена: {s.hourly_rate ?? '–'} ₽/час
                                  </div>
                                  {s.note && <div className="text-sm text-gray-700 mt-2">{s.note}</div>}
                                </>
                              )}
                            </div>
                          )
                        })}
                      </div>
                    )}
                    {tutorSubjects.length > 6 && (
                      <button
                        type="button"
                        onClick={() => setShowAllSubjects((value) => !value)}
                        className="mt-3 px-3 py-1.5 text-sm rounded-lg border border-gray-200 hover:bg-gray-50"
                      >
                        {showAllSubjects ? 'Свернуть' : 'Показать все'}
                      </button>
                    )}
                  </div>

                  <div className="bg-white border border-gray-200 rounded-2xl p-6">
                    <h3 className="text-lg font-semibold mb-3">Последние отзывы</h3>
                    {recentReviews.length === 0 ? (
                      <p className="text-gray-500">Отзывов пока нет.</p>
                    ) : (
                      <div className="space-y-3">
                        {recentReviews.map((review) => (
                          <div key={review.id} className="border border-gray-200 rounded-xl p-4">
                            <div className="flex items-center justify-between flex-wrap gap-2">
                              <div>
                                <div className="text-sm font-medium text-gray-800">{review.studentName || review.username || 'Студент'}</div>
                                <div className="text-amber-500 text-sm">
                                  {Array.from({ length: 5 }).map((_, index) => (
                                    <span key={index} className={index < review.rating ? 'opacity-100' : 'opacity-25'}>★</span>
                                  ))}
                                </div>
                              </div>
                              <div className="flex items-center gap-2">
                                <span className="text-xs text-gray-500">{formatDateTime(review.createdAt)}</span>
                                <button
                                  type="button"
                                  onClick={() => setReportReviewId(review.id)}
                                  className="text-xs px-2 py-1 rounded border border-red-200 text-red-700 hover:bg-red-50"
                                >
                                  Пожаловаться
                                </button>
                              </div>
                            </div>
                            <div className="text-sm text-gray-700 mt-2">{review.text || 'Без текста'}</div>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                </>
              )}

            </>
          )}

          {activeTab === 'materials' && (
            <div className="bg-white border border-gray-200 rounded-2xl p-6">
              <div className="flex items-center justify-between mb-4">
                <h2 className="text-xl font-semibold">Материалы</h2>
                {actorType === 'TUTOR' && (
                  <button
                    type="button"
                    onClick={() => setShowCreateMaterialModal(true)}
                    className="px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                  >
                    Добавить материал
                  </button>
                )}
              </div>
              {materials.length === 0 ? (
                <p className="text-gray-500">Материалы пока не найдены.</p>
              ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  {materials.map((m) => (
                    <div key={m.id} className="border border-gray-200 rounded-xl p-4">
                      <div className="font-medium text-gray-900">{m.title || 'Материал'}</div>
                      <div className="text-sm text-gray-500 mt-1">{m.description || ''}</div>
                      <div className="text-xs text-gray-500 mt-1">Создан: {formatDateTime(m.created_at)}</div>
                      <button
                        type="button"
                        onClick={() => void openMaterialContent(m)}
                        className="inline-block mt-3 text-sm text-blue-600 hover:underline"
                      >
                        Открыть материал
                      </button>
                      {actorType === 'TUTOR' && (
                        <>
                          <button
                            type="button"
                            onClick={() => {
                              setEditingMaterial(m)
                              setEditSelectedRecipients([])
                              setEditRecipientQuery('')
                              setEditRecipientSearchResults([])
                              setMaterialRecipients([])
                              void loadMaterialRecipients(m.id)
                              setEditMaterialForm({
                                title: m.title || '',
                                description: m.description || '',
                                visibility: m.visibility || 'PRIVATE',
                              })
                            }}
                            className="ml-3 inline-block mt-3 text-sm text-gray-700 hover:underline"
                          >
                            Редактировать
                          </button>
                          <button
                            type="button"
                            onClick={() => void handleDeleteMaterial(m.id)}
                            className="ml-3 inline-block mt-3 text-sm text-red-700 hover:underline"
                          >
                            Удалить
                          </button>
                        </>
                      )}
                    </div>
                  ))}
                </div>
              )}
              {editingMaterial && (
                <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
                  <div className="bg-white rounded-2xl border border-gray-200 shadow-lg w-full max-w-xl p-5">
                    <div className="flex items-center justify-between mb-3">
                      <h3 className="text-lg font-semibold">Редактирование материала</h3>
                      <button type="button" onClick={() => setEditingMaterial(null)}>✕</button>
                    </div>
                    <div className="space-y-3">
                      <input
                        value={editMaterialForm.title}
                        onChange={(e) => setEditMaterialForm((prev) => ({ ...prev, title: e.target.value }))}
                        className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                        placeholder="Заголовок"
                      />
                      <textarea
                        value={editMaterialForm.description}
                        onChange={(e) => setEditMaterialForm((prev) => ({ ...prev, description: e.target.value }))}
                        className="w-full px-3 py-2 border border-gray-200 rounded-lg min-h-[90px]"
                        placeholder="Описание"
                      />
                      <select
                        value={editMaterialForm.visibility}
                        onChange={(e) => setEditMaterialForm((prev) => ({ ...prev, visibility: e.target.value as Visibility }))}
                        className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                      >
                        <option value="PRIVATE">PRIVATE</option>
                        <option value="PUBLIC">PUBLIC</option>
                      </select>
                      <div className="border border-gray-200 rounded-xl p-3">
                        <div className="text-sm font-medium mb-2">Добавить получателей</div>
                        <div className="flex flex-wrap gap-2">
                          <input
                            value={editRecipientQuery}
                            onChange={(e) => setEditRecipientQuery(e.target.value)}
                            placeholder="Введите имя студента"
                            className="flex-1 px-3 py-2 border border-gray-200 rounded-lg"
                          />
                          <button
                            type="button"
                            onClick={() => void searchEditRecipients()}
                            className="px-3 py-2 rounded-lg border border-gray-200 hover:bg-gray-50"
                          >
                            {isSearchingRecipients ? 'Поиск...' : 'Найти'}
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setEditRecipientQuery('')
                              setEditRecipientSearchResults([])
                            }}
                            className="px-3 py-2 rounded-lg border border-gray-200 hover:bg-gray-50"
                          >
                            Сброс
                          </button>
                        </div>
                        {editRecipientSearchResults.length > 0 && (
                          <div className="mt-3 space-y-2">
                            {editRecipientSearchResults.map((item) => (
                              <div key={item.studentId} className="border border-gray-200 rounded-lg p-2 text-sm flex items-center justify-between gap-2">
                                <div className="flex items-center gap-2">
                                  {item.avatarUrl ? <img src={item.avatarUrl} alt="" className="h-7 w-7 rounded-full object-cover" /> : null}
                                  <span>{item.displayName || item.studentId}</span>
                                </div>
                                <button
                                  type="button"
                                  onClick={() => addEditRecipient(item)}
                                  className="px-2 py-1 text-xs rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                                >
                                  Добавить
                                </button>
                              </div>
                            ))}
                          </div>
                        )}
                        {editSelectedRecipients.length > 0 && (
                          <div className="mt-3 flex flex-wrap gap-2">
                            {editSelectedRecipients.map((recipient) => (
                              <span key={recipient.studentId} className="px-2 py-1 rounded-full bg-blue-50 text-blue-700 text-xs">
                                {recipient.displayName || recipient.studentId}
                                <button
                                  type="button"
                                  onClick={() =>
                                    setEditSelectedRecipients((prev) => prev.filter((item) => item.studentId !== recipient.studentId))
                                  }
                                  className="ml-2"
                                >
                                  ✕
                                </button>
                              </span>
                            ))}
                          </div>
                        )}
                        <div className="mt-4 border-t border-gray-100 pt-3">
                          <div className="text-sm font-medium mb-2">Текущий доступ</div>
                          {!Array.isArray(materialRecipients) || materialRecipients.length === 0 ? (
                            <div className="text-xs text-gray-500">Пока нет назначенных получателей</div>
                          ) : (
                            <div className="space-y-2">
                              {materialRecipients.map((recipient) => (
                                <div key={recipient.id} className="border border-gray-200 rounded-lg p-2 text-sm flex items-center justify-between gap-2">
                                  <div className="flex items-center gap-2">
                                    {materialRecipientNames[recipient.recipient_id]?.avatarUrl ? (
                                      <img
                                        src={materialRecipientNames[recipient.recipient_id]?.avatarUrl}
                                        alt=""
                                        className="h-8 w-8 rounded-full object-cover"
                                      />
                                    ) : null}
                                    <div>
                                      <div className="font-medium">
                                        {materialRecipientNames[recipient.recipient_id]?.displayName || recipient.recipient_id}
                                      </div>
                                      <div className="text-xs text-gray-500">ID: {recipient.recipient_id}</div>
                                      <div className="text-xs text-gray-500">Выдан: {formatDateTime(recipient.assigned_at)}</div>
                                    </div>
                                  </div>
                                  <button
                                    type="button"
                                    onClick={() => void revokeRecipientAccess(editingMaterial.id, recipient.recipient_id)}
                                    className="px-2 py-1 text-xs rounded-lg border border-red-200 text-red-700 hover:bg-red-50"
                                  >
                                    Убрать доступ
                                  </button>
                                </div>
                              ))}
                            </div>
                          )}
                        </div>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={async () => {
                        if (!editingMaterial) return
                        try {
                          await updateMaterial(editingMaterial.id, {
                            title: editMaterialForm.title,
                            description: editMaterialForm.description,
                            visibility: editMaterialForm.visibility,
                            metadata: {},
                          })
                          if (editSelectedRecipients.length > 0) {
                            await assignMaterialRecipients({
                              material_id: editingMaterial.id,
                              recipient_ids: editSelectedRecipients.map((item) => item.studentId),
                            })
                          }
                          const refreshed =
                            actorType === 'TUTOR' && tutorProfile?.id
                              ? await getTutorMaterials(tutorProfile.id)
                              : await getMyMaterials(actorType)
                          setMaterials(refreshed.content || [])
                          setEditingMaterial(null)
                        } catch (error) {
                          const message =
                            error instanceof Error ? error.message : 'Ошибка обновления материала'
                          setMaterialFormError(message)
                          setError(message)
                        }
                      }}
                      className="mt-4 px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                    >
                      Сохранить
                    </button>
                  </div>
                </div>
              )}
              {showCreateMaterialModal && actorType === 'TUTOR' && (
                <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
                  <div className="bg-white rounded-2xl border border-gray-200 shadow-lg w-full max-w-2xl max-h-[90vh] overflow-y-auto p-5">
                    <div className="flex items-center justify-between">
                      <h3 className="text-lg font-semibold">Создание материала</h3>
                      <button
                        type="button"
                        onClick={() => setShowCreateMaterialModal(false)}
                        className="text-gray-500 hover:text-gray-700"
                      >
                        ✕
                      </button>
                    </div>
                    {materialFormError && (
                      <div className="mt-3 text-xs text-red-600">{materialFormError}</div>
                    )}
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-3 mt-4">
                      <input
                        value={newMaterial.title}
                        onChange={(e) => setNewMaterial((prev) => ({ ...prev, title: e.target.value }))}
                        className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                        placeholder="Заголовок"
                      />
                      <select
                        value={newMaterial.visibility}
                        onChange={(e) => setNewMaterial((prev) => ({ ...prev, visibility: e.target.value as Visibility }))}
                        className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                      >
                        <option value="PRIVATE">PRIVATE</option>
                        <option value="PUBLIC">PUBLIC</option>
                      </select>
                      <textarea
                        value={newMaterial.description}
                        onChange={(e) => setNewMaterial((prev) => ({ ...prev, description: e.target.value }))}
                        className="w-full px-3 py-2 border border-gray-200 rounded-lg min-h-[80px] md:col-span-2"
                        placeholder="Описание"
                      />
                    </div>
                    <div className="mt-4">
                      <div className="text-sm font-medium mb-2">Получатели (поиск студента по имени)</div>
                      <div className="flex flex-wrap gap-2">
                        <input
                          value={recipientQuery}
                          onChange={(e) => setRecipientQuery(e.target.value)}
                          placeholder="Введите имя студента"
                          className="flex-1 px-3 py-2 border border-gray-200 rounded-lg"
                        />
                        <button
                          type="button"
                          onClick={() => void searchRecipientByEmail()}
                          className="px-3 py-2 rounded-lg border border-gray-200 hover:bg-gray-50"
                        >
                          {isSearchingRecipients ? 'Поиск...' : 'Найти'}
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setRecipientQuery('')
                            setRecipientSearchResults([])
                            setMaterialFormError(null)
                          }}
                          className="px-3 py-2 rounded-lg border border-gray-200 hover:bg-gray-50"
                        >
                          Сброс
                        </button>
                      </div>
                      {materialFormError && (
                        <div className="mt-2 text-xs text-red-600">{materialFormError}</div>
                      )}
                      {recipientSearchResults.length > 0 && (
                        <div className="mt-3 space-y-2">
                          {recipientSearchResults.map((item) => (
                            <div key={item.studentId} className="border border-gray-200 rounded-lg p-3 text-sm">
                              <div className="flex items-center gap-2">
                                {item.avatarUrl && (
                                  <img src={item.avatarUrl} alt="" className="h-8 w-8 rounded-full object-cover" />
                                )}
                                <div>
                                  <div className="font-medium">{item.displayName || 'Без имени'}</div>
                                  <div className="text-xs text-gray-500">{item.studentId}</div>
                                </div>
                              </div>
                              <div className="text-xs text-gray-500 mt-1">Для получения информации нажмите "Обзор".</div>
                              <div className="mt-2 flex flex-wrap gap-2">
                                <button
                                  type="button"
                                  onClick={() =>
                                    setMaterialFormError(
                                      `Студент: ${item.displayName || 'Без имени'} (${item.studentId})`,
                                    )
                                  }
                                  className="px-2 py-1 text-xs rounded-lg border border-gray-200 hover:bg-gray-50"
                                >
                                  Обзор
                                </button>
                                <button
                                  type="button"
                                  onClick={() => addRecipient(item)}
                                  className="px-2 py-1 text-xs rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                                >
                                  Добавить
                                </button>
                              </div>
                            </div>
                          ))}
                        </div>
                      )}
                      {selectedRecipients.length > 0 && (
                        <div className="mt-3 flex flex-wrap gap-2">
                          {selectedRecipients.map((recipient) => (
                            <span key={recipient.studentId} className="px-2 py-1 rounded-full bg-blue-50 text-blue-700 text-xs">
                              {recipient.displayName || recipient.studentId}
                              <button
                                type="button"
                                onClick={() =>
                                  setSelectedRecipients((prev) => prev.filter((item) => item.studentId !== recipient.studentId))
                                }
                                className="ml-2"
                              >
                                ✕
                              </button>
                            </span>
                          ))}
                        </div>
                      )}
                    </div>
                    <div className="mt-4 flex flex-wrap items-center gap-2">
                      <label className="px-4 py-2 rounded-lg border border-gray-200 hover:bg-gray-50 text-sm cursor-pointer">
                        Загрузить файл
                        <input
                          type="file"
                          className="hidden"
                          onChange={(event) => {
                            const file = event.target.files?.[0]
                            if (!file) return
                            void handleUploadMaterialFile(file)
                            event.currentTarget.value = ''
                          }}
                        />
                      </label>
                      <button
                        type="button"
                        onClick={() => void handleCreateMaterial()}
                        disabled={!uploadState?.verified || uploadState.uploading}
                        className="px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-50"
                      >
                        Создать материал
                      </button>
                    </div>
                    {uploadState && (
                      <div className="mt-3 text-sm text-gray-600">
                        <div className="flex justify-between">
                          <span>{uploadState.fileName}</span>
                          <span>{uploadState.verified ? 'VERIFIED' : `${uploadState.progress}%`}</span>
                        </div>
                        <div className="h-2 rounded bg-gray-100 overflow-hidden mt-1">
                          <div className="h-full bg-blue-600" style={{ width: `${uploadState.progress}%` }} />
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              )}
            </div>
          )}

          {activeTab === 'schedule' && (
            <div className="space-y-6">
              <div className="bg-white border border-gray-200 rounded-2xl p-6">
                <h2 className="text-xl font-semibold mb-4">Мои встречи</h2>
                <BookingsPage />
              </div>
              {actorType === 'TUTOR' && (
                <div className="bg-white border border-gray-200 rounded-2xl p-6">
                  <SchedulePage />
                </div>
              )}
              {actorType === 'STUDENT' && (
                <div className="bg-white border border-gray-200 rounded-2xl p-6">
                  <h3 className="text-lg font-semibold mb-3">Личные заметки (напоминания)</h3>
                  {reminderError && <div className="mb-3 text-xs text-red-600">{reminderError}</div>}
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                    <input
                      type="datetime-local"
                      value={newReminder.start_time}
                      onChange={(e) => setNewReminder((prev) => ({ ...prev, start_time: e.target.value }))}
                      className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                    />
                    <input
                      type="datetime-local"
                      value={newReminder.end_time}
                      onChange={(e) => setNewReminder((prev) => ({ ...prev, end_time: e.target.value }))}
                      className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                    />
                    <input
                      value={newReminder.title}
                      onChange={(e) => setNewReminder((prev) => ({ ...prev, title: e.target.value }))}
                      className="w-full px-3 py-2 border border-gray-200 rounded-lg md:col-span-2"
                      placeholder="Заголовок"
                    />
                    <textarea
                      value={newReminder.note}
                      onChange={(e) => setNewReminder((prev) => ({ ...prev, note: e.target.value }))}
                      className="w-full px-3 py-2 border border-gray-200 rounded-lg min-h-[90px] md:col-span-2"
                      placeholder="Заметка"
                    />
                  </div>
                  <button
                    type="button"
                    onClick={async () => {
                      try {
                        setReminderError(null)
                        if (!newReminder.title.trim()) {
                          setReminderError('Необходимо указать заголовок')
                          return
                        }
                        
                        let startTimeFormatted = ''
                        let endTimeFormatted = ''
                        
                        if (newReminder.start_time) {
                          const startDate = new Date(newReminder.start_time)
                          if (!Number.isNaN(startDate.getTime())) {
                            const startDay = String(startDate.getDate()).padStart(2, '0')
                            const startMonth = String(startDate.getMonth() + 1).padStart(2, '0')
                            const startYear = startDate.getFullYear()
                            const startHours = String(startDate.getHours()).padStart(2, '0')
                            const startMinutes = String(startDate.getMinutes()).padStart(2, '0')
                            startTimeFormatted = `${startDay}.${startMonth}.${startYear} ${startHours}:${startMinutes}`
                          }
                        }
                        
                        if (newReminder.end_time) {
                          const endDate = new Date(newReminder.end_time)
                          if (!Number.isNaN(endDate.getTime())) {
                            const endDay = String(endDate.getDate()).padStart(2, '0')
                            const endMonth = String(endDate.getMonth() + 1).padStart(2, '0')
                            const endYear = endDate.getFullYear()
                            const endHours = String(endDate.getHours()).padStart(2, '0')
                            const endMinutes = String(endDate.getMinutes()).padStart(2, '0')
                            endTimeFormatted = `${endDay}.${endMonth}.${endYear} ${endHours}:${endMinutes}`
                          }
                        }
                        
                        const reminderPayload: { title: string; start_time?: string; end_time?: string; note?: string } = {
                          title: newReminder.title.trim(),
                        }
                        if (startTimeFormatted) {
                          reminderPayload.start_time = startTimeFormatted
                        }
                        if (endTimeFormatted) {
                          reminderPayload.end_time = endTimeFormatted
                        }
                        if (newReminder.note?.trim()) {
                          reminderPayload.note = newReminder.note.trim()
                        }
                        await createStudentReminder(reminderPayload)
                        const items = await getMyStudentReminders(0, 50)
                        setReminders(items)
                        setNewReminder({ start_time: '', end_time: '', title: '', note: '' })
                      } catch (error) {
                        setReminderError(error instanceof Error ? error.message : 'Не удалось создать заметку')
                      }
                    }}
                    className="mt-3 px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700"
                  >
                    Добавить заметку
                  </button>
                  <div className="mt-4 space-y-2">
                    {reminders.map((reminder) => (
                      <div key={reminder.id} className="border border-gray-200 rounded-xl p-3">
                        {editingReminderId === reminder.id ? (
                          <div className="space-y-2">
                            <input
                              type="datetime-local"
                              value={editingReminder.start_time}
                              onChange={(e) => setEditingReminder((prev) => ({ ...prev, start_time: e.target.value }))}
                              className="w-full px-2 py-1 border border-gray-200 rounded text-sm"
                            />
                            <input
                              type="datetime-local"
                              value={editingReminder.end_time}
                              onChange={(e) => setEditingReminder((prev) => ({ ...prev, end_time: e.target.value }))}
                              className="w-full px-2 py-1 border border-gray-200 rounded text-sm"
                            />
                            <input
                              value={editingReminder.title}
                              onChange={(e) => setEditingReminder((prev) => ({ ...prev, title: e.target.value }))}
                              className="w-full px-2 py-1 border border-gray-200 rounded text-sm"
                              placeholder="Заголовок"
                            />
                            <textarea
                              value={editingReminder.note}
                              onChange={(e) => setEditingReminder((prev) => ({ ...prev, note: e.target.value }))}
                              className="w-full px-2 py-1 border border-gray-200 rounded text-sm"
                              placeholder="Заметка"
                            />
                            <div className="flex gap-2">
                              <button
                                type="button"
                                onClick={async () => {
                                  try {
                                    setReminderError(null)
                                    const updatePayload: { title?: string; start_time?: string; end_time?: string; note?: string } = {}
                                    
                                    if (editingReminder.title.trim()) {
                                      updatePayload.title = editingReminder.title.trim()
                                    }
                                    
                                    if (editingReminder.start_time) {
                                      const startDate = new Date(editingReminder.start_time)
                                      if (!Number.isNaN(startDate.getTime())) {
                                        const day = String(startDate.getDate()).padStart(2, '0')
                                        const month = String(startDate.getMonth() + 1).padStart(2, '0')
                                        const year = startDate.getFullYear()
                                        const hours = String(startDate.getHours()).padStart(2, '0')
                                        const minutes = String(startDate.getMinutes()).padStart(2, '0')
                                        updatePayload.start_time = `${day}.${month}.${year} ${hours}:${minutes}`
                                      }
                                    }
                                    
                                    if (editingReminder.end_time) {
                                      const endDate = new Date(editingReminder.end_time)
                                      if (!Number.isNaN(endDate.getTime())) {
                                        const day = String(endDate.getDate()).padStart(2, '0')
                                        const month = String(endDate.getMonth() + 1).padStart(2, '0')
                                        const year = endDate.getFullYear()
                                        const hours = String(endDate.getHours()).padStart(2, '0')
                                        const minutes = String(endDate.getMinutes()).padStart(2, '0')
                                        updatePayload.end_time = `${day}.${month}.${year} ${hours}:${minutes}`
                                      }
                                    }
                                    
                                    if (editingReminder.note?.trim()) {
                                      updatePayload.note = editingReminder.note.trim()
                                    }
                                    
                                    await updateStudentReminder(reminder.id, updatePayload)
                                    const items = await getMyStudentReminders(0, 50)
                                    setReminders(items)
                                    setEditingReminderId(null)
                                    setEditingReminder({ start_time: '', end_time: '', title: '', note: '' })
                                  } catch (error) {
                                    setReminderError(error instanceof Error ? error.message : 'Не удалось обновить заметку')
                                  }
                                }}
                                className="px-2 py-1 text-xs bg-blue-600 text-white rounded hover:bg-blue-700"
                              >
                                Сохранить
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  setEditingReminderId(null)
                                  setEditingReminder({ start_time: '', end_time: '', title: '', note: '' })
                                }}
                                className="px-2 py-1 text-xs border border-gray-200 rounded hover:bg-gray-50"
                              >
                                Отмена
                              </button>
                            </div>
                          </div>
                        ) : (
                          <>
                            <div className="text-sm font-medium">{reminder.title}</div>
                            <div className="text-xs text-gray-500 mt-1">
                              {formatDateTime(reminder.start_time)} - {formatDateTime(reminder.end_time)}
                            </div>
                            {reminder.note && <div className="text-sm text-gray-600 mt-2">{reminder.note}</div>}
                            <div className="flex gap-2 mt-2">
                              <button
                                type="button"
                                onClick={() => {
                                  setEditingReminder({
                                    start_time: parseDateTimeToLocal(reminder.start_time),
                                    end_time: parseDateTimeToLocal(reminder.end_time),
                                    title: reminder.title,
                                    note: reminder.note || '',
                                  })
                                  setEditingReminderId(reminder.id)
                                }}
                                className="px-2 py-1 text-xs text-blue-600 hover:underline"
                              >
                                Редактировать
                              </button>
                              <button
                                type="button"
                                onClick={async () => {
                                  try {
                                    await deleteStudentReminder(reminder.id)
                                    const items = await getMyStudentReminders(0, 50)
                                    setReminders(items)
                                  } catch (error) {
                                    setReminderError(error instanceof Error ? error.message : 'Не удалось удалить заметку')
                                  }
                                }}
                                className="px-2 py-1 text-xs text-red-600 hover:underline"
                              >
                                Удалить
                              </button>
                            </div>
                          </>
                        )}
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}

          {activeTab === 'preferences' && actorType === 'STUDENT' && (
            <div className="bg-white border border-gray-200 rounded-2xl p-6">
              <h2 className="text-xl font-semibold mb-4">Предпочтения</h2>
              <p className="text-gray-600 text-sm mb-4">
                Начальная и максимальная стоимость занятия используются по умолчанию в фильтрах на странице «Преподаватели».
              </p>
              {preferencesError && <div className="mb-3 text-sm text-red-600">{preferencesError}</div>}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4 max-w-md">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Начальная стоимость (мин.), ₽</label>
                  <input
                    type="number"
                    min={0}
                    value={preferencesForm.min_price}
                    onChange={(e) => setPreferencesForm((p) => ({ ...p, min_price: e.target.value }))}
                    className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                    placeholder="Не указано"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Максимальная стоимость за занятие, ₽</label>
                  <input
                    type="number"
                    min={0}
                    value={preferencesForm.max_price}
                    onChange={(e) => setPreferencesForm((p) => ({ ...p, max_price: e.target.value }))}
                    className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                    placeholder="Не указано"
                  />
                </div>
              </div>
              <button
                type="button"
                disabled={preferencesSaving}
                onClick={async () => {
                  if (!studentProfile?.id) return
                  setPreferencesError(null)
                  setPreferencesSaving(true)
                  try {
                    const updated = await updateMyPreferences(studentProfile.id, {
                      min_price: preferencesForm.min_price ? Number(preferencesForm.min_price) : undefined,
                      max_price: preferencesForm.max_price ? Number(preferencesForm.max_price) : undefined,
                    })
                    setStudentPreferences(updated)
                    setMessage('Предпочтения сохранены')
                    setError('')
                  } catch (err) {
                    const msg = err instanceof Error ? err.message : 'Не удалось сохранить'
                    setPreferencesError(msg)
                  } finally {
                    setPreferencesSaving(false)
                  }
                }}
                className="mt-4 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50"
              >
                {preferencesSaving ? 'Сохранение...' : 'Сохранить'}
              </button>
            </div>
          )}

          {activeTab === 'confidentiality' && (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
              <div className="bg-white border border-gray-200 rounded-2xl p-6">
                <h2 className="text-lg font-semibold mb-4">Смена пароля</h2>
                <form onSubmit={handlePasswordChange} className="space-y-4">
                  <div>
                    <label className="block text-sm font-medium mb-1">Текущий пароль</label>
                    <input
                      type="password"
                      value={oldPassword}
                      onChange={(e) => setOldPassword(e.target.value)}
                      className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                      required
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-medium mb-1">Новый пароль</label>
                    <input
                      type="password"
                      value={newPassword}
                      onChange={(e) => setNewPassword(e.target.value)}
                      className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                      required
                      minLength={12}
                    />
                  </div>
                  <button
                    type="submit"
                    className="w-full px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700"
                  >
                    Сохранить пароль
                  </button>
                </form>
              </div>

              <div className="bg-white border border-gray-200 rounded-2xl p-6">
                <h2 className="text-lg font-semibold mb-4">Смена Email</h2>
                <form onSubmit={handleEmailChange} className="space-y-4">
                  <div>
                    <label className="block text-sm font-medium mb-1">Новый Email</label>
                    <input
                      type="email"
                      value={newEmail}
                      onChange={(e) => setNewEmail(e.target.value)}
                      className="w-full px-3 py-2 border border-gray-200 rounded-lg"
                      required
                    />
                  </div>
                  <button
                    type="submit"
                    className="w-full px-4 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700"
                  >
                    Сохранить Email
                  </button>
                </form>
              </div>
            </div>
          )}

          {activeTab === 'support' && (
            <SupportTabContent />
          )}
        </section>
      </div>
      <ConfirmDialog
        open={isActorSwitchConfirmOpen}
        title="Смена профиля"
        message={`Вы уверены, что хотите переключиться на профиль "${pendingActorType === 'TUTOR' ? 'Преподаватель' : 'Студент'}"?`}
        confirmText="Переключить"
        cancelText="Отмена"
        onCancel={() => {
          setIsActorSwitchConfirmOpen(false)
          setPendingActorType(null)
        }}
        onConfirm={() => {
          if (pendingActorType) {
            setActorTypeState(pendingActorType)
          }
          setIsActorSwitchConfirmOpen(false)
          setPendingActorType(null)
        }}
      />
      {reportReviewId && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
          <div className="bg-white rounded-xl p-6 max-w-sm w-full shadow-xl">
            <h3 className="font-semibold text-gray-900 mb-2">Пожаловаться на отзыв</h3>
            <p className="text-sm text-gray-600 mb-4">Отправить жалобу на этот отзыв модераторам?</p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setReportReviewId(null)}
                className="px-3 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
              >
                Отмена
              </button>
              <button
                type="button"
                disabled={reportingReviewId === reportReviewId}
                onClick={async () => {
                  if (!reportReviewId) return
                  setReportingReviewId(reportReviewId)
                  try {
                    await reportReview(reportReviewId)
                    setReportReviewId(null)
                  } finally {
                    setReportingReviewId(null)
                  }
                }}
                className="px-3 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50"
              >
                Пожаловаться
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}