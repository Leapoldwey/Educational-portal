import { materialClient } from '@/shared/api/clients'
import { apiConfig } from '@/shared/api/config'

const PREFIX = '/api/v1/materials'

export type Visibility = 'PUBLIC' | 'PRIVATE'

export interface AttachmentInitRequest {
  filename: string
  content_type: string
  size: number
}

export interface AttachmentInitResponse {
  attachment_id: string
  upload_url: string
  expires_at?: string
  storage_key?: string
}

export interface AttachmentCompleteRequest {
  attachment_id: string
  size: number
}

export interface AttachmentCompleteResponse {
  attachment_id: string
  storage_key?: string
}

export interface MaterialDto {
  id: string
  tutor_id: string
  title: string
  description?: string
  s3_key?: string
  content_type?: string
  sizeBytes?: number
  visibility: Visibility
  metadata?: Record<string, unknown>
  created_at?: string
  updated_at?: string
}

export interface PageMaterialDto {
  totalElements: number
  totalPages: number
  size: number
  content: MaterialDto[]
  number: number
  first: boolean
  last: boolean
  empty: boolean
}

export interface CreatingMaterialRequest {
  title: string
  description?: string
  visibility: Visibility
  metadata?: Record<string, unknown>
  attachment_id: string
}

export interface CreatingMaterialRecipientRequest {
  material_id: string
  recipient_ids: string[]
}

export interface MaterialRecipientDto {
  id: string
  material_id: string
  recipient_id: string
  assigned_by_tutor_id: string
  assigned_at: string
  seen: boolean
}

export interface RemoveMaterialRecipientRequest {
  material_id: string
  recipient_ids: string[]
}

export async function getMyMaterials(actorType: 'TUTOR' | 'STUDENT', page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await materialClient.get<PageMaterialDto>(`${PREFIX}?${params}`, {
    headers: { 'X-Actor-Type': actorType },
  })
  return data
}

export async function getTutorMaterials(tutorId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await materialClient.get<PageMaterialDto>(`${PREFIX}/by-tutor/${tutorId}?${params}`)
  return data
}

export function getMaterialFileUrl(material: MaterialDto): string | null {
  const metadata = material.metadata || {}
  const fromMetadata =
    metadata['url'] ||
    metadata['file_url'] ||
    metadata['download_url'] ||
    metadata['presigned_url']
  if (typeof fromMetadata === 'string' && fromMetadata.trim()) return fromMetadata
  if (material.s3_key && /^https?:\/\//.test(material.s3_key)) return material.s3_key
  return `${apiConfig.material}${PREFIX}/${material.id}`
}

export async function initMaterialAttachment(payload: AttachmentInitRequest) {
  const { data } = await materialClient.post<any>(`${PREFIX}/attachments/init`, payload)
  const attachment_id = data?.attachment_id || data?.attachmentId || data?.id
  const upload_url = data?.upload_url || data?.uploadUrl || data?.presignedUrl || data?.url
  const storage_key = data?.storage_key || data?.storageKey || data?.key
  if (!attachment_id || !upload_url) {
    throw new Error('Некорректный ответ init загрузки материала')
  }
  return { attachment_id, upload_url, storage_key } as AttachmentInitResponse
}

export async function completeMaterialAttachment(payload: AttachmentCompleteRequest) {
  const { data } = await materialClient.post<any>(
    `${PREFIX}/attachments/complete`,
    payload,
  )
  const attachment_id = data?.attachment_id || data?.attachmentId || data?.id || payload.attachment_id
  const storage_key = data?.storage_key || data?.storageKey || data?.key
  return { attachment_id, storage_key } as AttachmentCompleteResponse
}

export async function createMaterial(payload: CreatingMaterialRequest) {
  const { data } = await materialClient.post<MaterialDto>(PREFIX, payload)
  return data
}

export async function updateMaterial(
  materialId: string,
  payload: Partial<Pick<CreatingMaterialRequest, 'title' | 'description' | 'visibility' | 'metadata' | 'attachment_id'>>,
) {
  const { data } = await materialClient.put<MaterialDto>(`${PREFIX}/${materialId}`, payload)
  return data
}

export async function assignMaterialRecipients(payload: CreatingMaterialRecipientRequest) {
  const { data } = await materialClient.post<MaterialRecipientDto[]>(
    `${PREFIX}/assign-recipient`,
    payload,
  )
  return data
}

export async function getMaterialRecipients(materialId: string) {
  const attempts = [
    () => materialClient.get<MaterialRecipientDto[]>(`${PREFIX}/${materialId}/recipients`, { params: { page: 0, size: 200 } })
  ]
  for (const attempt of attempts) {
    try {
      const { data } = await attempt()
      const normalized = Array.isArray(data)
        ? data
        : Array.isArray((data as any)?.content)
          ? (data as any).content
          : Array.isArray((data as any)?.items)
            ? (data as any).items
            : []
      return normalized
    } catch {
      
    }
  }
  return []
}

export async function removeMaterialRecipients(payload: RemoveMaterialRecipientRequest) {
  const recipientIds = Array.from(new Set(payload.recipient_ids.filter(Boolean)))
  if (!payload.material_id || recipientIds.length === 0) return []
  const removed: MaterialRecipientDto[] = []
  let lastError: unknown = null

  for (const recipientId of recipientIds) {
    try {
      await materialClient.delete(`${PREFIX}/${payload.material_id}/${recipientId}`)
      removed.push({
        id: `${payload.material_id}:${recipientId}`,
        material_id: payload.material_id,
        recipient_id: recipientId,
        assigned_by_tutor_id: '',
        assigned_at: '',
        seen: false,
      })
    } catch (error) {
      lastError = error
    }
  }

  if (removed.length === recipientIds.length) return removed
  throw (lastError ?? new Error('Не удалось удалить доступ у получателя'))
}

export async function deleteMaterial(materialId: string) {
  const candidates = [
    `${PREFIX}/${materialId}`,
    `${PREFIX}/soft-delete/${materialId}`,
  ]
  let lastError: unknown = null
  for (const url of candidates) {
    try {
      await materialClient.delete(url)
      return
    } catch (error) {
      lastError = error
    }
  }
  throw lastError
}

export interface MaterialOpenResponse {
  url: string
  presigned_url?: string
  download_url?: string
}

export async function openMaterial(materialId: string, actorType: 'TUTOR' | 'STUDENT') {
  const { data } = await materialClient.get<MaterialOpenResponse>(
    `${PREFIX}/${materialId}/open`,
    { headers: { 'X-Actor-Type': actorType } }
  )
  return data
}

export async function getMaterialPresignedUrl(materialId: string, actorType: 'TUTOR' | 'STUDENT'): Promise<string> {
  const response = await openMaterial(materialId, actorType)
  return response.url || response.presigned_url || response.download_url || ''
}

export async function downloadMaterial(materialId: string, actorType: 'TUTOR' | 'STUDENT'): Promise<void> {
  const { apiConfig } = await import('@/shared/api/config')
  const { downloadFile } = await import('@/shared/utils/fileDownload')
  await downloadFile(
    `${apiConfig.material}/api/v1/materials/${materialId}/download`,
    {
      actorType,
      defaultFilename: 'material',
    }
  )
}
