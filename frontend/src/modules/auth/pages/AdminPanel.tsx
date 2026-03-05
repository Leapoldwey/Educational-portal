import { useEffect, useState } from 'react'
import { Link, useSearchParams, useLocation } from 'react-router-dom'
import { useAuth } from '@/modules/auth/api/useAuth'
import { getUsersPage, getRolesPage, searchUsersByEmail, deleteRole } from '@/modules/auth/api/adminApi'
import type { RoleDto, PageUserDto, PageRoleDto } from '@/modules/auth/types/types'
import { useErrorHandler } from '@/shared/hooks/useErrorHandler'
import { PreservedLink } from '@/shared/components/PreservedLink'
import { ConfirmDialog } from '@/shared/components/ConfirmDialog'
import {
  activateAllDraftTutors,
  activateTutorProfile,
  getTutorsByStatus,
  softDeleteTutorProfile,
  type TutorProfileStatus,
  type TutorProfileDto,
} from '@/modules/tutor/api/tutorApi'
import { getReportedReviews, verifyReview, deleteReview } from '@/modules/review/api/reviewApi'
import { getLogsPage, getLogById, type CentralAuditDto, type PageCentralAuditDto } from '@/modules/logs/api/logsApi'
import { AdminStatsCards } from '@/modules/auth/components/AdminStatsCards'
import { AdminUsersSection } from '@/modules/auth/components/AdminUsersSection'
import { AdminRolesSection } from '@/modules/auth/components/AdminRolesSection'
import { AdminDraftTutorsSection } from '@/modules/auth/components/AdminDraftTutorsSection'
import { AdminReviewsSection } from '@/modules/auth/components/AdminReviewsSection'
import { AdminLogsModal } from '@/modules/auth/components/AdminLogsModal'
import type { PageReviewDto } from '@/modules/review/api/reviewApi'

export function AdminPanel() {
  const { user } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const location = useLocation()
  const [usersPage, setUsersPage] = useState<PageUserDto | null>(null)
  const [rolesPage, setRolesPage] = useState<PageRoleDto | null>(null)
  const [draftTutors, setDraftTutors] = useState<TutorProfileDto[]>([])
  const [tutorStatusFilter, setTutorStatusFilter] = useState<TutorProfileStatus>('DRAFT')
  const [isActivatingDraft, setIsActivatingDraft] = useState(false)
  const [emailSearch, setEmailSearch] = useState(searchParams.get('email') || '')
  const { startLoading, stopLoading } = useErrorHandler()

  const [roleToDelete, setRoleToDelete] = useState<RoleDto | null>(null)
  const [deleteModalOpen, setDeleteModalOpen] = useState(false)
  const [draftToReject, setDraftToReject] = useState<TutorProfileDto | null>(null)
  const [reportedReviewsPage, setReportedReviewsPage] = useState<PageReviewDto | null>(null)
  const [reportedReviewsPageNum, setReportedReviewsPageNum] = useState(0)
  const [reportedReviewsPageSize] = useState(10)
  const [logsModalOpen, setLogsModalOpen] = useState(false)
  const [logsPage, setLogsPage] = useState<PageCentralAuditDto | null>(null)
  const [logsPageNum, setLogsPageNum] = useState(0)
  const [logsPageSize] = useState(20)
  const [logsLoading, setLogsLoading] = useState(false)
  const [selectedLog, setSelectedLog] = useState<CentralAuditDto | null>(null)
  const [selectedLogLoading, setSelectedLogLoading] = useState(false)

  const usersPageNum = parseInt(searchParams.get('usersPage') || '0')
  const emailFilter = (searchParams.get('email') || '').trim()
  const [usersPageSize, setUsersPageSize] = useState(10)
  const rolesPageNum = parseInt(searchParams.get('rolesPage') || '0')
  const [rolesPageSize, setRolesPageSize] = useState(10)
  const draftTutorsPageNum = parseInt(searchParams.get('draftTutorsPage') || '0')
  const [draftTutorsPageSize, setDraftTutorsPageSize] = useState(10)
  const [draftTutorsTotal, setDraftTutorsTotal] = useState(0)
  const [draftTutorsTotalPages, setDraftTutorsTotalPages] = useState(0)

  const { error, isLoading, handleError, clearError } = useErrorHandler()

  const userRoles = user?.roles || []
  const isSuperAdmin = userRoles.includes('ROLE_SUPERADMIN')
  const isAdmin = isSuperAdmin || userRoles.includes('ROLE_ADMIN')

  const loadUsers = async (page: number, size: number) => {
    try {
      const data = emailFilter
        ? await searchUsersByEmail(emailFilter, { page, size })
        : await getUsersPage({ page, size })
      setUsersPage(data)
    } catch (err) {
      handleError(err)
    }
  }

  const loadRoles = async (page: number, size: number) => {
    try {
      const data = await getRolesPage({ page, size })
      setRolesPage(data)
    } catch (err) {
      const isForbidden = err instanceof Error && (err as any).status === 403
      if (isForbidden && !isSuperAdmin) return
      handleError(err)
    }
  }

  const handleUsersPageChange = (page: number) => {
    const newParams = new URLSearchParams(searchParams)
    newParams.set('usersPage', page.toString())
    setSearchParams(newParams)
  }

  const handleUserSearch = () => {
    const params = new URLSearchParams(searchParams)
    if (emailSearch.trim()) {
      params.set('email', emailSearch.trim())
    } else {
      params.delete('email')
    }
    params.set('usersPage', '0')
    setSearchParams(params)
  }

  const handleRolesPageChange = (page: number) => {
    const newParams = new URLSearchParams(searchParams)
    newParams.set('rolesPage', page.toString())
    setSearchParams(newParams)
  }

  const handleDeleteRole = async (roleId: string) => {
    try {
      await deleteRole(roleId)
      await loadRoles(rolesPageNum, rolesPageSize)
      clearError()
    } catch (err) {
      handleError(err)
    }
  }

  const handleDeleteClick = (role: RoleDto) => {
    setRoleToDelete(role)
    setDeleteModalOpen(true)
  }

  const confirmDeleteRole = async () => {
    if (roleToDelete) {
      await handleDeleteRole(roleToDelete.id)
      setDeleteModalOpen(false)
      setRoleToDelete(null)
    }
  }

  const handleActivateAllDraft = async () => {
    try {
      setIsActivatingDraft(true)
      await activateAllDraftTutors()
      const refreshed = await getTutorsByStatus('DRAFT', draftTutorsPageNum, draftTutorsPageSize)
      setDraftTutors(refreshed.content || [])
      setDraftTutorsTotal(refreshed.totalElements || 0)
      setDraftTutorsTotalPages(refreshed.totalPages || 0)
    } catch (err) {
      handleError(err)
    } finally {
      setIsActivatingDraft(false)
    }
  }

  const handleActivateOne = async (tutor: TutorProfileDto) => {
    try {
      await activateTutorProfile(tutor.id)
      setDraftTutors((prev) => prev.filter((item) => item.id !== tutor.id))
    } catch (err) {
      handleError(err)
    }
  }

  const handleRejectDraft = async () => {
    if (!draftToReject) return
    try {
      await softDeleteTutorProfile(draftToReject.id)
      setDraftTutors((prev) => prev.filter((item) => item.id !== draftToReject.id))
    } catch (err) {
      handleError(err)
    } finally {
      setDraftToReject(null)
    }
  }

  const handleVerifyReview = async (reviewId: string) => {
    try {
      await verifyReview(reviewId)
      const next = await getReportedReviews(reportedReviewsPageNum, reportedReviewsPageSize)
      setReportedReviewsPage(next)
    } catch (err) {
      handleError(err)
    }
  }

  const handleDeleteReview = async (reviewId: string) => {
    if (!window.confirm('Удалить отзыв?')) return
    try {
      await deleteReview(reviewId)
      const next = await getReportedReviews(reportedReviewsPageNum, reportedReviewsPageSize)
      setReportedReviewsPage(next)
    } catch (err) {
      handleError(err)
    }
  }

  const handleLogSelect = async (logId: string) => {
    setSelectedLogLoading(true)
    try {
      const detail = await getLogById(logId)
      setSelectedLog(detail)
    } catch {
      setSelectedLog(null)
    } finally {
      setSelectedLogLoading(false)
    }
  }

  useEffect(() => {
    if (!isAdmin) {
      stopLoading()
      return
    }

    const loadData = async () => {
      startLoading()
      clearError()

      try {
        await loadUsers(usersPageNum, usersPageSize)

        if (isSuperAdmin) {
          await loadRoles(rolesPageNum, rolesPageSize)
        }
        try {
          const draftResponse = await getTutorsByStatus(tutorStatusFilter, draftTutorsPageNum, draftTutorsPageSize)
          setDraftTutors(draftResponse.content || [])
          setDraftTutorsTotal(draftResponse.totalElements || 0)
          setDraftTutorsTotalPages(draftResponse.totalPages || 0)
        } catch {
          setDraftTutors([])
          setDraftTutorsTotal(0)
          setDraftTutorsTotalPages(0)
        }
        try {
          const reported = await getReportedReviews(reportedReviewsPageNum, reportedReviewsPageSize)
          setReportedReviewsPage(reported)
        } catch {
          setReportedReviewsPage(null)
        }
      } catch (err) {
        const isForbiddenError = err instanceof Error && (err as any).status === 403
        if (!isForbiddenError) {
          handleError(err)
        }
      } finally {
        stopLoading()
      }
    }

    loadData()
  }, [isAdmin, usersPageNum, usersPageSize, rolesPageNum, rolesPageSize, emailFilter, tutorStatusFilter, draftTutorsPageNum, draftTutorsPageSize, reportedReviewsPageNum, reportedReviewsPageSize])

  useEffect(() => {
    setEmailSearch(emailFilter)
  }, [emailFilter])

  useEffect(() => {
    if (!logsModalOpen) return
    setLogsLoading(true)
    getLogsPage(logsPageNum, logsPageSize)
      .then(setLogsPage)
      .catch(() => setLogsPage(null))
      .finally(() => setLogsLoading(false))
  }, [logsModalOpen, logsPageNum, logsPageSize])

  useEffect(() => {
    const current = location.pathname + location.search
    sessionStorage.setItem('admin:return', current)
  }, [location.pathname, location.search])

  if (!isAdmin) {
    return (
      <div className="container mx-auto p-4">
        <h1 className="text-2xl font-bold text-red-600">Доступ запрещен</h1>
        <p className="mt-2">Для доступа к этой странице необходимы права ADMIN или SUPERADMIN.</p>
        <Link
          to="/"
          className="mt-4 inline-block px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600"
        >
          На главную
        </Link>
      </div>
    )
  }

  if (isLoading) {
    return <div className="container mx-auto p-4">Загрузка данных...</div>
  }

  if (error) {
    return (
      <div className="container mx-auto p-4">
        <div className="bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded">
          {error}
        </div>
        <button
          onClick={() => setSearchParams(new URLSearchParams())}
          className="mt-4 px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600"
        >
          Попробовать снова
        </button>
      </div>
    )
  }

  return (
    <div className="container mx-auto px-4 py-6">
      <h1 className="text-3xl font-bold mb-6">Панель администратора</h1>

      <ConfirmDialog
        open={deleteModalOpen}
        title="Удаление роли"
        message={`Вы уверены, что хотите удалить роль "${roleToDelete?.name}"? Это действие нельзя отменить.`}
        confirmText="Удалить"
        cancelText="Отмена"
        danger
        onConfirm={confirmDeleteRole}
        onCancel={() => {
          setDeleteModalOpen(false)
          setRoleToDelete(null)
        }}
      />
      <ConfirmDialog
        open={!!draftToReject}
        title="Отклонить профиль преподавателя"
        message={`Вы уверены, что хотите отклонить профиль "${draftToReject?.display_name || draftToReject?.id}"?`}
        confirmText="Удалить"
        cancelText="Отмена"
        danger
        onConfirm={handleRejectDraft}
        onCancel={() => setDraftToReject(null)}
      />

      {error && (
        <div className="mb-6 bg-red-100 border border-red-400 text-red-700 px-4 py-3 rounded">
          {error}
        </div>
      )}

      <div className="mb-6 p-4 bg-blue-50 rounded-lg">
        <div className="flex items-center">
          <span className="mr-2">👑</span>
          <p className="text-blue-800">
            Вы вошли как: <span className="font-semibold">{user?.email}</span>
            <span className="ml-2 px-2 py-1 bg-blue-200 text-blue-800 rounded text-sm">
              {isSuperAdmin ? 'SUPERADMIN' : 'ADMIN'}
            </span>
          </p>
        </div>
        {!isSuperAdmin && (
          <p className="mt-2 text-sm text-blue-600">
            Примечание: Только пользователи с ролью SUPERADMIN могут управлять ролями и некоторыми функциями администратора.
          </p>
        )}
      </div>

      <AdminStatsCards usersPage={usersPage} rolesPage={rolesPage} />

      <AdminUsersSection
        usersPage={usersPage}
        usersPageNum={usersPageNum}
        usersPageSize={usersPageSize}
        emailSearch={emailSearch}
        onEmailSearchChange={setEmailSearch}
        onUserSearch={handleUserSearch}
        onSearchReset={() => {
          setEmailSearch('')
          const params = new URLSearchParams(searchParams)
          params.delete('email')
          params.set('usersPage', '0')
          setSearchParams(params)
        }}
        onPageChange={handleUsersPageChange}
        onPageSizeChange={setUsersPageSize}
      />

      <AdminDraftTutorsSection
        draftTutors={draftTutors}
        draftTutorsTotal={draftTutorsTotal}
        draftTutorsTotalPages={draftTutorsTotalPages}
        draftTutorsPageNum={draftTutorsPageNum}
        draftTutorsPageSize={draftTutorsPageSize}
        tutorStatusFilter={tutorStatusFilter}
        isActivatingDraft={isActivatingDraft}
        searchParams={searchParams}
        onTutorStatusFilterChange={setTutorStatusFilter}
        onPageSizeChange={setDraftTutorsPageSize}
        onPageChange={(page) => {
          const newParams = new URLSearchParams(searchParams)
          newParams.set('draftTutorsPage', page.toString())
          setSearchParams(newParams)
        }}
        onActivateAll={handleActivateAllDraft}
        onActivateOne={handleActivateOne}
        onRejectClick={setDraftToReject}
        setSearchParams={setSearchParams}
      />

      {isSuperAdmin && (
        <AdminRolesSection
          rolesPage={rolesPage}
          rolesPageNum={rolesPageNum}
          rolesPageSize={rolesPageSize}
          onPageChange={handleRolesPageChange}
          onPageSizeChange={setRolesPageSize}
          onDeleteClick={handleDeleteClick}
        />
      )}

      {isSuperAdmin && (
        <div className="bg-white shadow rounded-lg p-4 mb-6">
          <div className="flex items-center justify-between gap-3">
            <div>
              <h2 className="text-xl font-semibold">Управление предметами</h2>
              <p className="text-sm text-gray-500 mt-1">Создание, редактирование и удаление предметов вынесено на отдельную страницу</p>
            </div>
            <PreservedLink
              to="/admin/subjects"
              className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700"
            >
              Открыть раздел предметов
            </PreservedLink>
          </div>
        </div>
      )}

      {isAdmin && !isSuperAdmin && (
        <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4 mb-6">
          <h3 className="text-lg font-semibold text-yellow-800 mb-2">Ограниченный доступ</h3>
          <p className="text-yellow-700">
            Вы имеете роль ADMIN, но для управления ролями и некоторыми функциями
            администратора необходима роль SUPERADMIN.
          </p>
        </div>
      )}

      <AdminReviewsSection
        reportedReviewsPage={reportedReviewsPage}
        reportedReviewsPageNum={reportedReviewsPageNum}
        onPageChange={setReportedReviewsPageNum}
        onVerify={handleVerifyReview}
        onDelete={handleDeleteReview}
      />

      <div className="mt-6 p-4 bg-gray-50 rounded-lg">
        <h3 className="text-lg font-semibold mb-3">Быстрые действия</h3>
        <div className="flex flex-wrap gap-2">
          <PreservedLink
            to="/admin/students"
            className="px-4 py-2 bg-purple-500 text-white rounded hover:bg-purple-600"
          >
            Управление студентами
          </PreservedLink>
          <button
            onClick={() => {
              setLogsModalOpen(true)
              setLogsPageNum(0)
              setSelectedLog(null)
            }}
            className="px-4 py-2 bg-indigo-500 text-white rounded hover:bg-indigo-600"
          >
            Просмотр системных логов
          </button>
          <button className="px-4 py-2 bg-yellow-500 text-white rounded hover:bg-yellow-600">
            Отправить объявление
          </button>
        </div>
      </div>

      <AdminLogsModal
        isOpen={logsModalOpen}
        onClose={() => setLogsModalOpen(false)}
        logsPage={logsPage}
        logsPageNum={logsPageNum}
        logsPageSize={logsPageSize}
        logsLoading={logsLoading}
        selectedLog={selectedLog}
        selectedLogLoading={selectedLogLoading}
        onPageChange={setLogsPageNum}
        onLogSelect={handleLogSelect}
      />
    </div>
  )
}
