import { apiRequest } from '../../lib/api'
import type { PagedResponse } from '../requests/types'

export interface AuditEventSummaryDto {
  id: string
  actorId: string | null
  action: string
  entityType: string
  entityId: string
  summary: string
  correlationId: string | null
  createdAt: string
}

export interface AuditEventDetailDto extends AuditEventSummaryDto {
  changes: Record<string, unknown> | null
}

export function fetchAuditEvents(
  accessToken: string,
  filters: { action?: string; entityType?: string; page?: number },
): Promise<PagedResponse<AuditEventSummaryDto>> {
  const params = new URLSearchParams()
  if (filters.action?.trim()) params.set('action', filters.action.trim())
  if (filters.entityType?.trim()) params.set('entityType', filters.entityType.trim())
  params.set('page', String(filters.page ?? 0))
  params.set('size', '20')
  return apiRequest<PagedResponse<AuditEventSummaryDto>>(`/audit?${params.toString()}`, {
    accessToken,
  })
}

export function fetchAuditEventDetail(
  accessToken: string,
  id: string,
): Promise<AuditEventDetailDto> {
  return apiRequest<AuditEventDetailDto>(`/audit/${id}`, { accessToken })
}
