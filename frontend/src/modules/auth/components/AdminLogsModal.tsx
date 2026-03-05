import { Pagination } from '@/shared/components/Pagination'
import type { CentralAuditDto, PageCentralAuditDto } from '@/modules/logs/api/logsApi'

type AdminLogsModalProps = {
  isOpen: boolean
  onClose: () => void
  logsPage: PageCentralAuditDto | null
  logsPageNum: number
  logsPageSize: number
  logsLoading: boolean
  selectedLog: CentralAuditDto | null
  selectedLogLoading: boolean
  onPageChange: (page: number) => void
  onLogSelect: (logId: string) => void
}

export function AdminLogsModal({
  isOpen,
  onClose,
  logsPage,
  logsPageNum,
  logsLoading,
  selectedLog,
  selectedLogLoading,
  onPageChange,
  onLogSelect,
}: AdminLogsModalProps) {
  if (!isOpen) return null

  return (
    <div className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
      <div className="bg-white rounded-xl shadow-xl max-w-4xl w-full max-h-[90vh] flex flex-col">
        <div className="p-4 border-b flex justify-between items-center">
          <h3 className="text-lg font-semibold">Системные логи</h3>
          <button
            onClick={onClose}
            className="p-2 rounded-lg hover:bg-gray-100"
          >
            Закрыть
          </button>
        </div>
        <div className="p-4 overflow-auto flex-1">
          {logsLoading ? (
            <p className="text-gray-500">Загрузка...</p>
          ) : logsPage?.content?.length ? (
            <div className="overflow-x-auto">
              <table className="min-w-full text-sm">
                <thead>
                  <tr className="bg-gray-50">
                    <th className="px-3 py-2 text-left font-medium text-gray-700">id</th>
                    <th className="px-3 py-2 text-left font-medium text-gray-700">audit_id</th>
                    <th className="px-3 py-2 text-left font-medium text-gray-700">actor_id</th>
                    <th className="px-3 py-2 text-left font-medium text-gray-700">action</th>
                    <th className="px-3 py-2 text-left font-medium text-gray-700">entity_type</th>
                    <th className="px-3 py-2 text-left font-medium text-gray-700">created_at</th>
                    <th className="px-3 py-2 text-left font-medium text-gray-700">success</th>
                  </tr>
                </thead>
                <tbody>
                  {logsPage.content.map((log) => (
                    <tr
                      key={log.id}
                      className="border-t hover:bg-gray-50 cursor-pointer"
                      onClick={() => onLogSelect(log.id)}
                    >
                      <td className="px-3 py-2 font-mono truncate max-w-[100px]" title={log.id}>{log.id}</td>
                      <td className="px-3 py-2 font-mono truncate max-w-[100px]" title={log.audit_id}>{log.audit_id}</td>
                      <td className="px-3 py-2 font-mono truncate max-w-[100px]" title={log.actor_id}>{log.actor_id}</td>
                      <td className="px-3 py-2">{log.action}</td>
                      <td className="px-3 py-2">{log.entity_type}</td>
                      <td className="px-3 py-2 text-gray-600">{log.created_at}</td>
                      <td className="px-3 py-2">{log.success ? 'да' : 'нет'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <p className="text-gray-500">Логов нет</p>
          )}
          {logsPage && logsPage.totalPages > 1 && (
            <div className="mt-4">
              <Pagination
                currentPage={logsPageNum}
                totalPages={logsPage.totalPages}
                onPageChange={onPageChange}
              />
            </div>
          )}
        </div>
        {(selectedLog || selectedLogLoading) && (
          <div className="p-4 border-t bg-gray-50">
            <h4 className="font-medium mb-2">Детали лога</h4>
            {selectedLogLoading ? (
              <p className="text-gray-500 text-sm">Загрузка...</p>
            ) : selectedLog ? (
              <pre className="text-xs bg-white p-3 rounded border overflow-auto max-h-40">
                {JSON.stringify(selectedLog, null, 2)}
              </pre>
            ) : null}
          </div>
        )}
      </div>
    </div>
  )
}
