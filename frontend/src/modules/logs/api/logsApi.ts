import { logsClient } from '@/shared/api/clients'

const PREFIX = '/api/v1/logs'

export interface CentralAuditDto {
  id: string
  audit_id: string
  actor_id: string
  action: string
  entity_type: string
  created_at: string
  success: boolean
}

export interface PageCentralAuditDto {
  content: CentralAuditDto[]
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
  empty: boolean
}

export async function getLogsPage(page = 0, size = 20) {
  const { data } = await logsClient.get<PageCentralAuditDto>(PREFIX, {
    params: { page, size },
  })
  return data
}

export async function getLogById(id: string) {
  const { data } = await logsClient.get<CentralAuditDto>(`${PREFIX}/${id}`)
  return data
}
