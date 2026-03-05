import { notificationClient } from '@/shared/api/client'

export interface NotificationDto {
  id: string
  user_id?: string
  title?: string
  message?: string
  body?: string
  read?: boolean
  is_read?: boolean
  status?: string
  created_at?: string
  createdAt?: string
}

type PageResponse<T> = {
  content: T[]
  totalElements?: number
  totalPages?: number
  number?: number
  size?: number
}

export async function getMyNotifications(page = 0, size = 20) {
  const candidates = [
    `/api/v1/notifications?page=${page}&size=${size}`,
    `/api/v1/notifications/me?page=${page}&size=${size}`,
    `/api/v1/notification?page=${page}&size=${size}`,
  ]
  for (const url of candidates) {
    try {
      const { data } = await notificationClient.get<any>(url)
      const source = Array.isArray(data) ? data : data?.content || data?.items || []
      return (source as any[]).map((item) => {
        const payload = (item?.data && typeof item.data === 'object') ? item.data : item
        const status = payload?.status as string | undefined
        const isReadByStatus = status ? status.toUpperCase() === 'READ' : undefined
        return {
          id: payload?.id || payload?.notification_id || payload?.notificationId || '',
          user_id: payload?.user_id || payload?.userId,
          title: payload?.title || 'Уведомление',
          body: payload?.body || payload?.message || payload?.text || '',
          message: payload?.message,
          status,
          read: payload?.read ?? payload?.is_read ?? isReadByStatus ?? false,
          is_read: payload?.is_read ?? payload?.read ?? isReadByStatus ?? false,
          created_at: payload?.created_at || payload?.createdAt,
          createdAt: payload?.createdAt || payload?.created_at,
        } as NotificationDto
      }).filter((item) => Boolean(item.id))
    } catch {
      
    }
  }
  return []
}

export async function markNotificationAsRead(notificationId: string) {
  if (!notificationId) return
  const candidates = [
    () => notificationClient.post(`/api/v1/notifications/${notificationId}/read`),
    () => notificationClient.patch(`/api/v1/notifications/${notificationId}/read`),
    () => notificationClient.post(`/api/v1/notification/${notificationId}/read`),
    () => notificationClient.patch(`/api/v1/notification/${notificationId}/read`),
  ]
  for (const call of candidates) {
    try {
      await call()
      return
    } catch {
      
    }
  }
}

