import { supportClient } from '@/shared/api/clients'

const PREFIX = '/api/v1/supports/tickets'

export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'CLOSED'

export interface TicketDto {
  id: string
  user_id: string
  assigned_to_id?: string
  subject: string
  status: TicketStatus
  created_at: string
  updated_at?: string
  closed_at?: string
}

export interface PageTicketDto {
  content: TicketDto[]
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
  empty: boolean
}

export interface CreatingTicketRequest {
  subject: string
  message: string
}

export interface MessageDto {
  id: string
  ticket_id: string
  author_id: string
  author_role: 'SUPPORT' | 'USER'
  content: string
  created_at: string
}

export interface PageMessageDto {
  content: MessageDto[]
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
  empty: boolean
}

export async function createTicket(payload: CreatingTicketRequest) {
  const { data } = await supportClient.post<TicketDto>(PREFIX, payload)
  return data
}

export async function getMyTickets(page = 0, size = 20) {
  const { data } = await supportClient.get<PageTicketDto>(`${PREFIX}/me`, {
    params: { page, size },
  })
  return data
}

export async function getAllTickets(page = 0, size = 20) {
  const { data } = await supportClient.get<PageTicketDto>(PREFIX, {
    params: { page, size },
  })
  return data
}

export async function getTicketsByUserId(userId: string, page = 0, size = 20) {
  const { data } = await supportClient.get<PageTicketDto>(`${PREFIX}/${userId}`, {
    params: { page, size },
  })
  return data
}

export async function getOpenTickets(page = 0, size = 20) {
  const { data } = await supportClient.get<PageTicketDto>(`${PREFIX}/open`, {
    params: { page, size },
  })
  return data
}

export async function getMyInProgressTickets(page = 0, size = 20) {
  const { data } = await supportClient.get<PageTicketDto>(`${PREFIX}/in-progress/me`, {
    params: { page, size },
  })
  return data
}

export async function getTicketMessages(ticketId: string, page = 0, size = 50) {
  const { data } = await supportClient.get<PageMessageDto>(`${PREFIX}/${ticketId}/messages`, {
    params: { page, size },
  })
  return data
}

export async function sendTicketMessage(ticketId: string, content: string) {
  const { data } = await supportClient.post<MessageDto>(`${PREFIX}/${ticketId}/messages/send`, {
    content,
  })
  return data
}

export async function takeTicket(ticketId: string) {
  const { data } = await supportClient.post<TicketDto>(`${PREFIX}/take/${ticketId}`)
  return data
}

export async function closeTicket(ticketId: string) {
  const { data } = await supportClient.post<TicketDto>(`${PREFIX}/close/${ticketId}`)
  return data
}
