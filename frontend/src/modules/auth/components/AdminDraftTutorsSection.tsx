import { Pagination } from '@/shared/components/Pagination'
import { PageSizeSelector } from '@/shared/components/PageSizeSelector'
import { PreservedLink } from '@/shared/components/PreservedLink'
import type { TutorProfileStatus, TutorProfileDto } from '@/modules/tutor/api/tutorApi'

type AdminDraftTutorsSectionProps = {
  draftTutors: TutorProfileDto[]
  draftTutorsTotal: number
  draftTutorsTotalPages: number
  draftTutorsPageNum: number
  draftTutorsPageSize: number
  tutorStatusFilter: TutorProfileStatus
  isActivatingDraft: boolean
  searchParams: URLSearchParams
  onTutorStatusFilterChange: (status: TutorProfileStatus) => void
  onPageSizeChange: (size: number) => void
  onPageChange: (page: number) => void
  onActivateAll: () => void
  onActivateOne: (tutor: TutorProfileDto) => void
  onRejectClick: (tutor: TutorProfileDto) => void
  setSearchParams: (params: URLSearchParams) => void
}

export function AdminDraftTutorsSection({
  draftTutors,
  draftTutorsTotal,
  draftTutorsTotalPages,
  draftTutorsPageNum,
  draftTutorsPageSize,
  tutorStatusFilter,
  isActivatingDraft,
  searchParams,
  onTutorStatusFilterChange,
  onPageSizeChange,
  onPageChange,
  onActivateAll,
  onActivateOne,
  onRejectClick,
  setSearchParams,
}: AdminDraftTutorsSectionProps) {
  return (
    <div className="bg-white shadow rounded-lg p-4 mb-6">
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3">
        <div>
          <h2 className="text-xl font-semibold">DRAFT-профили преподавателей</h2>
          <p className="text-sm text-gray-500 mt-1">
            Управление профилями преподавателей по статусам
          </p>
        </div>
        <select
          value={tutorStatusFilter}
          onChange={(e) => onTutorStatusFilterChange(e.target.value as TutorProfileStatus)}
          className="px-3 py-2 border border-gray-200 rounded-lg text-sm bg-white"
        >
          <option value="DRAFT">DRAFT (pending)</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="BLOCKED">BLOCKED</option>
          <option value="ARCHIVED">ARCHIVED</option>
        </select>
        <button
          disabled={draftTutors.length === 0 || isActivatingDraft || tutorStatusFilter !== 'DRAFT'}
          onClick={onActivateAll}
          className="px-4 py-2 bg-emerald-600 text-white rounded-lg hover:bg-emerald-700 disabled:opacity-50"
        >
          Активировать всех DRAFT
        </button>
      </div>
      <div className="mt-4 flex justify-between items-center mb-4">
        <PageSizeSelector
          pageSize={draftTutorsPageSize}
          onPageSizeChange={(size) => {
            onPageSizeChange(size)
            const newParams = new URLSearchParams(searchParams)
            newParams.set('draftTutorsPage', '0')
            setSearchParams(newParams)
          }}
        />
        <span className="text-sm text-gray-600">
          Показано {draftTutors.length} из {draftTutorsTotal} профилей
        </span>
      </div>
      <div className="mt-4 space-y-2">
        {draftTutors.length === 0 && (
          <div className="text-sm text-gray-500">Профилей со статусом {tutorStatusFilter} не найдено</div>
        )}
        {draftTutors.map((tutor) => (
          <div key={tutor.id} className="border border-gray-200 rounded-lg p-3 flex flex-col md:flex-row md:items-center md:justify-between gap-3">
            <div>
              <div className="font-medium text-gray-900">{tutor.display_name || tutor.id}</div>
              <div className="text-xs text-gray-500">{tutor.user_id}</div>
              <div className="mt-1 text-xs text-gray-600">Статус: {tutor.status || tutorStatusFilter}</div>
            </div>
            <button
              onClick={() => onActivateOne(tutor)}
              className="px-3 py-1.5 bg-blue-50 text-blue-700 rounded-lg hover:bg-blue-100 text-sm"
            >
              Активировать
            </button>
            <PreservedLink
              to={`/tutors/${tutor.id}`}
              className="px-3 py-1.5 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 text-sm"
            >
              Просмотр
            </PreservedLink>
            <button
              onClick={() => onRejectClick(tutor)}
              className="px-3 py-1.5 bg-red-50 text-red-700 rounded-lg hover:bg-red-100 text-sm"
            >
              Отклонить
            </button>
          </div>
        ))}
      </div>
      {draftTutorsTotalPages > 1 && (
        <div className="mt-4">
          <Pagination
            currentPage={draftTutorsPageNum}
            totalPages={draftTutorsTotalPages}
            onPageChange={onPageChange}
          />
        </div>
      )}
    </div>
  )
}
