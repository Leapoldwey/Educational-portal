import { chatClient } from '@/shared/api/clients'

const PREFIX = '/api/v1/chats'

export interface AttachmentDto {
  id?: string
  key: string
  url: string
  filename?: string
  mimeType?: string
  size?: number
}

export interface ConversationDto {
  id: string
  type: 'DIRECT' | 'GROUP' | 'BOOKING'
  title?: string
  participants?: { userId: string; role: string; displayName?: string; avatarUrl?: string }[]
  lastMessage?: { id?: string; content?: string; createdAt?: string } | string
  unreadCount?: number
  createdAt?: string
  updatedAt?: string
  metadata?: Record<string, unknown>
}

export interface ChatMessageDto {
  id: string
  conversationId: string
  content: string
  tempId?: string
  fromUserId: string
  createdAt: string
  deleted?: boolean
  attachments?: AttachmentDto[]
}

export interface PageMessageDto {
  totalElements: number
  totalPages: number
  size: number
  content: ChatMessageDto[]
  number: number
  numberOfElements?: number
  first?: boolean
  last?: boolean
  empty?: boolean
}

export interface PageConversationDto {
  totalElements: number
  totalPages: number
  size: number
  content: ConversationDto[]
  number: number
}

export interface ChatAttachmentInitRequest {
  filename: string
  content_type: string
  size: number
}

export interface ChatAttachmentInitResponse {
  attachment_id: string
  upload_url: string
  expires_at?: string
  storage_key?: string
}

export interface ChatAttachmentCompleteRequest {
  attachment_id: string
  size: number
}

export interface ChatAttachmentCompleteResponse {
  attachment_id: string
  storage_key?: string
}

export interface RenameConversationRequest {
  new_title: string
}

export interface ParticipantRoleChangeRequest {
  role: string
}

export interface CreateConversationRequest {
  participant_ids: string[]
  title?: string
  type: 'DIRECT' | 'GROUP' | 'BOOKING'
  snapshots?: Record<string, { displayName?: string; avatarUrl?: string }>
}

export interface CreateMessageRequest {
  content: string
  attachment_ids?: string[]
}

type ConversationRaw = {
  id: string
  type: 'DIRECT' | 'GROUP' | 'BOOKING'
  title?: string
  unread_count?: number
  created_at?: string
  updated_at?: string
  metadata?: Record<string, unknown>
  participants?: Array<{ userId: string; role: string; displayName?: string; avatarUrl?: string }>
  last_message?: { id?: string; content?: string; created_at?: string } | string
}

type MessageRaw = {
  id: string
  conversation_id: string
  content?: string
  text?: string
  message_text?: string
  from_user_id: string
  created_at: string
  deleted?: boolean
  attachments?: Array<{
    id?: string
    key: string
    url: string
    filename?: string
    mime_type?: string
    size?: number
  }>
}

function mapConversation(raw: ConversationRaw): ConversationDto {
  return {
    id: raw.id,
    type: raw.type,
    title: raw.title,
    unreadCount: raw.unread_count,
    createdAt: raw.created_at,
    updatedAt: raw.updated_at,
    metadata: raw.metadata,
    participants: raw.participants,
    lastMessage:
      typeof raw.last_message === 'string'
        ? raw.last_message
        : raw.last_message
          ? { id: raw.last_message.id, content: raw.last_message.content, createdAt: raw.last_message.created_at }
          : undefined,
  }
}

function mapMessage(raw: MessageRaw): ChatMessageDto {
  return {
    id: raw.id,
    conversationId: raw.conversation_id,
    content: raw.content ?? raw.text ?? raw.message_text ?? '',
    fromUserId: raw.from_user_id,
    createdAt: raw.created_at,
    deleted: raw.deleted,
    attachments: (raw.attachments || []).map((a) => ({
      id: a.id,
      key: a.key,
      url: a.url,
      filename: a.filename,
      mimeType: a.mime_type,
      size: a.size,
    })),
  }
}

export async function getMyConversations() {
  const { data } = await chatClient.get<{
    content: ConversationRaw[]
    totalElements: number
    totalPages: number
    number: number
    size: number
  }>(`${PREFIX}`, { params: { page: 0, size: 50 } })
  return {
    ...data,
    content: (data.content || []).map(mapConversation),
  } as PageConversationDto
}

export async function searchConversationsByTitle(title: string, page = 0, size = 50) {
  const { data } = await chatClient.get<{
    content: ConversationRaw[]
    totalElements: number
    totalPages: number
    number: number
    size: number
  }>(`${PREFIX}/search`, { params: { title, page, size } })
  return {
    ...data,
    content: (data.content || []).map(mapConversation),
  } as PageConversationDto
}

export async function getConversation(id: string) {
  const { data } = await chatClient.get<ConversationRaw>(`${PREFIX}/${id}`)
  return mapConversation(data)
}

export async function getMessages(conversationId: string, before?: string, limit = 50) {
  const { data } = await chatClient.get<Omit<PageMessageDto, 'content'> & { content: MessageRaw[] }>(
    `${PREFIX}/${conversationId}/messages`,
    {
      params: { before, page: 0, size: limit },
    },
  )
  return {
    ...data,
    content: ((data as any).content || (data as any).items || []).map(mapMessage),
  } as PageMessageDto
}

export async function searchMessagesByText(conversationId: string, text: string, page = 0, size = 50) {
  const { data } = await chatClient.get<Omit<PageMessageDto, 'content'> & { content: MessageRaw[] }>(
    `${PREFIX}/${conversationId}/messages/search`,
    {
      params: { text, page, size },
    },
  )
  return {
    ...data,
    content: ((data as any).content || (data as any).items || []).map(mapMessage),
  } as PageMessageDto
}

export async function renameConversation(conversationId: string, payload: RenameConversationRequest) {
  const { data } = await chatClient.patch(`${PREFIX}/${conversationId}/rename`, payload)
  return data
}

export async function changeParticipantRole(
  conversationId: string,
  participantId: string,
  payload: ParticipantRoleChangeRequest,
) {
  await chatClient.patch(`${PREFIX}/${conversationId}/participants/${participantId}`, payload)
}

export async function deleteConversationForAll(conversationId: string) {
  await chatClient.delete(`${PREFIX}/${conversationId}/all`)
}

export async function deleteMessageForEveryone(conversationId: string, messageId: string) {
  await chatClient.delete(`${PREFIX}/${conversationId}/messages/${messageId}`)
}

export async function initChatAttachment(
  conversationId: string,
  payload: ChatAttachmentInitRequest,
) {
  const { data } = await chatClient.post<ChatAttachmentInitResponse>(
    `${PREFIX}/${conversationId}/attachments/init`,
    payload,
  )
  return data
}

export async function completeChatAttachment(
  conversationId: string,
  payload: ChatAttachmentCompleteRequest,
) {
  const { data } = await chatClient.post<ChatAttachmentCompleteResponse>(
    `${PREFIX}/${conversationId}/attachments/complete`,
    payload,
  )
  return data
}

export async function editMessage(conversationId: string, messageId: string, message_text: string) {
  const { data } = await chatClient.patch<MessageRaw>(`${PREFIX}/${conversationId}/messages/${messageId}`, {
    message_text,
  })
  return mapMessage(data)
}

export async function findMessageById(messageId: string) {
  const { data } = await chatClient.get<MessageRaw>(`${PREFIX}/messages/${messageId}`)
  return mapMessage(data)
}

export async function removeConversationForMe(conversationId: string) {
  await chatClient.delete(`${PREFIX}/${conversationId}/me`)
}

export async function createConversation(payload: CreateConversationRequest) {
  const { data } = await chatClient.post<ConversationRaw>(PREFIX, payload)
  return mapConversation(data)
}

export async function sendMessage(conversationId: string, payload: CreateMessageRequest) {
  const { data } = await chatClient.post<MessageRaw>(`${PREFIX}/${conversationId}/messages`, payload)
  return mapMessage(data)
}
