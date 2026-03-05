import { Pagination } from '@/shared/components/Pagination'
import type { ReviewDto, PageReviewDto } from '@/modules/review/api/reviewApi'

type AdminReviewsSectionProps = {
  reportedReviewsPage: PageReviewDto | null
  reportedReviewsPageNum: number
  onPageChange: (page: number) => void
  onVerify: (reviewId: string) => void
  onDelete: (reviewId: string) => void
}

export function AdminReviewsSection({
  reportedReviewsPage,
  reportedReviewsPageNum,
  onPageChange,
  onVerify,
  onDelete,
}: AdminReviewsSectionProps) {
  return (
    <div className="bg-white shadow rounded-lg p-4 mb-6">
      <h2 className="text-xl font-semibold mb-4">Модерация отзывов (REPORTED)</h2>
      {!reportedReviewsPage?.content?.length ? (
        <p className="text-gray-500 text-sm">Нет отзывов на модерации</p>
      ) : (
        <>
          <div className="overflow-x-auto">
            <table className="min-w-full">
              <thead>
                <tr className="bg-gray-50">
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">tutor_id</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">student_id</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">booking_id</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Текст</th>
                  <th className="px-4 py-3 text-left text-sm font-medium text-gray-700">Действия</th>
                </tr>
              </thead>
              <tbody>
                {reportedReviewsPage.content.map((r: ReviewDto) => (
                  <tr key={r.id} className="border-t hover:bg-gray-50">
                    <td className="px-4 py-3 text-sm font-mono truncate max-w-[120px]" title={r.tutorId}>{r.tutorId}</td>
                    <td className="px-4 py-3 text-sm font-mono truncate max-w-[120px]" title={r.studentId}>{r.studentId}</td>
                    <td className="px-4 py-3 text-sm font-mono truncate max-w-[120px]" title={r.bookingId || ''}>{r.bookingId || '–'}</td>
                    <td className="px-4 py-3 text-sm text-gray-700 max-w-xs truncate" title={r.text}>{r.text || '–'}</td>
                    <td className="px-4 py-3">
                      <div className="flex gap-2">
                        <button
                          onClick={() => onVerify(r.id)}
                          className="px-3 py-1 bg-green-100 text-green-800 rounded text-sm hover:bg-green-200"
                        >
                          Одобрить
                        </button>
                        <button
                          onClick={() => onDelete(r.id)}
                          className="px-3 py-1 bg-red-100 text-red-800 rounded text-sm hover:bg-red-200"
                        >
                          Удалить
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {reportedReviewsPage.totalPages > 1 && (
            <div className="mt-4">
              <Pagination
                currentPage={reportedReviewsPageNum}
                totalPages={reportedReviewsPage.totalPages}
                onPageChange={onPageChange}
              />
            </div>
          )}
        </>
      )}
    </div>
  )
}
