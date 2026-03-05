import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '@/modules/auth/api/useAuth'
import { createSubject, deleteSubject, getSubjectsPage, updateSubject } from '@/modules/tutor/api/tutorApi'
import type { SubjectDto } from '@/modules/tutor/types/types'

export function AdminSubjectsPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [subjects, setSubjects] = useState<SubjectDto[]>([])
  const [subjectForm, setSubjectForm] = useState({ name: '', category: '', description: '' })
  const [editingSubjectId, setEditingSubjectId] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(false)

  const isSuperAdmin = (user?.roles || []).includes('ROLE_SUPERADMIN')

  const loadSubjects = async () => {
    try {
      setIsLoading(true)
      const page = await getSubjectsPage({ page: 0, size: 300 })
      setSubjects(page.content || [])
      setError(null)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось загрузить предметы')
    } finally {
      setIsLoading(false)
    }
  }

  useEffect(() => {
    if (!isSuperAdmin) {
      navigate('/admin')
      return
    }
    void loadSubjects()
  }, [isSuperAdmin, navigate])

  if (!isSuperAdmin) return null

  return (
    <div className="container mx-auto px-4 py-6">
      <div className="flex flex-wrap items-center justify-between gap-3 mb-6">
        <h1 className="text-3xl font-bold">Управление предметами</h1>
        <Link to="/admin" className="px-4 py-2 bg-gray-100 text-gray-700 rounded hover:bg-gray-200">
          Назад в админ-панель
        </Link>
      </div>

      {error && (
        <div className="mb-4 bg-red-100 border border-red-300 text-red-700 rounded p-3 text-sm">{error}</div>
      )}

      <div className="bg-white rounded-2xl border border-gray-200 p-5 mb-6">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <input
            value={subjectForm.name}
            onChange={(e) => setSubjectForm((prev) => ({ ...prev, name: e.target.value }))}
            className="px-3 py-2 border border-gray-300 rounded-lg"
            placeholder="Название предмета"
          />
          <input
            value={subjectForm.category}
            onChange={(e) => setSubjectForm((prev) => ({ ...prev, category: e.target.value }))}
            className="px-3 py-2 border border-gray-300 rounded-lg"
            placeholder="Категория"
          />
          <input
            value={subjectForm.description}
            onChange={(e) => setSubjectForm((prev) => ({ ...prev, description: e.target.value }))}
            className="px-3 py-2 border border-gray-300 rounded-lg"
            placeholder="Описание"
          />
        </div>
        <div className="mt-4 flex flex-wrap gap-2">
          <button
            type="button"
            onClick={async () => {
              try {
                if (!subjectForm.name.trim()) return
                if (editingSubjectId) {
                  const updated = await updateSubject(editingSubjectId, {
                    name: subjectForm.name.trim(),
                    category: subjectForm.category.trim(),
                    description: subjectForm.description.trim(),
                  })
                  setSubjects((prev) => prev.map((item) => (item.id === editingSubjectId ? updated : item)))
                } else {
                  const created = await createSubject({
                    name: subjectForm.name.trim(),
                    category: subjectForm.category.trim(),
                    description: subjectForm.description.trim(),
                  })
                  setSubjects((prev) => [created, ...prev])
                }
                setEditingSubjectId(null)
                setSubjectForm({ name: '', category: '', description: '' })
                setError(null)
              } catch (err) {
                setError(err instanceof Error ? err.message : 'Не удалось сохранить предмет')
              }
            }}
            className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700"
          >
            {editingSubjectId ? 'Сохранить изменения' : 'Добавить предмет'}
          </button>
          <button
            type="button"
            onClick={() => {
              setEditingSubjectId(null)
              setSubjectForm({ name: '', category: '', description: '' })
            }}
            className="px-4 py-2 border border-gray-200 rounded-lg hover:bg-gray-50"
          >
            Очистить
          </button>
        </div>
      </div>

      <div className="bg-white rounded-2xl border border-gray-200 p-5">
        {isLoading ? (
          <div className="text-gray-500">Загрузка...</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full">
              <thead>
                <tr className="bg-gray-50">
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Код</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Название</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Категория</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Описание</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Действия</th>
                </tr>
              </thead>
              <tbody>
                {subjects.map((subject) => (
                  <tr key={subject.id} className="border-t hover:bg-gray-50">
                    <td className="px-4 py-3 text-sm">{subject.code}</td>
                    <td className="px-4 py-3 text-sm font-medium">{subject.name}</td>
                    <td className="px-4 py-3 text-sm">{subject.category}</td>
                    <td className="px-4 py-3 text-sm">{subject.description}</td>
                    <td className="px-4 py-3">
                      <div className="flex gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setEditingSubjectId(subject.id)
                            setSubjectForm({
                              name: subject.name || '',
                              category: subject.category || '',
                              description: subject.description || '',
                            })
                          }}
                          className="px-3 py-1 bg-blue-100 text-blue-700 rounded text-sm hover:bg-blue-200"
                        >
                          Редактировать
                        </button>
                        <button
                          type="button"
                          onClick={async () => {
                            try {
                              await deleteSubject(subject.id)
                              setSubjects((prev) => prev.filter((item) => item.id !== subject.id))
                            } catch (err) {
                              setError(err instanceof Error ? err.message : 'Не удалось удалить предмет')
                            }
                          }}
                          className="px-3 py-1 bg-red-100 text-red-700 rounded text-sm hover:bg-red-200"
                        >
                          Удалить
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
                {subjects.length === 0 && (
                  <tr>
                    <td colSpan={5} className="px-4 py-5 text-center text-sm text-gray-500">
                      Предметы не найдены
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  )
}
