import { apiRequest } from '../../lib/api'
import type { PagedResponse } from '../requests/types'

export interface NotificationDto {
  id: string
  type: string
  title: string
  body: string
  resourceType: string | null
  resourceId: string | null
  readAt: string | null
  createdAt: string
}

export function fetchNotifications(
  accessToken: string,
  page = 0,
): Promise<PagedResponse<NotificationDto>> {
  return apiRequest<PagedResponse<NotificationDto>>(
    `/notifications?page=${page}&size=20`,
    { accessToken },
  )
}

export function markNotificationRead(
  accessToken: string,
  id: string,
): Promise<NotificationDto> {
  return apiRequest<NotificationDto>(`/notifications/${id}/read`, {
    method: 'POST',
    accessToken,
  })
}

export function markAllNotificationsRead(accessToken: string): Promise<{ markedRead: number }> {
  return apiRequest<{ markedRead: number }>('/notifications/read-all', {
    method: 'POST',
    accessToken,
  })
}
