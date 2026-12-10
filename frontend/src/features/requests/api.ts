import { apiRequest } from '../../lib/api'
import type {
  CategoryDto,
  CommentVisibility,
  PagedResponse,
  RequestCommentDto,
  RequestPriority,
  RequestStatus,
  ServiceRequestDto,
  TransitionAction,
} from './types'

export interface RequestListFilters {
  status?: RequestStatus | ''
  priority?: RequestPriority | ''
  search?: string
  page?: number
  size?: number
}

export function fetchCategories(accessToken: string): Promise<CategoryDto[]> {
  return apiRequest<CategoryDto[]>('/categories', { accessToken })
}

export function fetchRequests(
  accessToken: string,
  filters: RequestListFilters,
): Promise<PagedResponse<ServiceRequestDto>> {
  const params = new URLSearchParams()
  if (filters.status) params.set('status', filters.status)
  if (filters.priority) params.set('priority', filters.priority)
  if (filters.search?.trim()) params.set('search', filters.search.trim())
  params.set('page', String(filters.page ?? 0))
  params.set('size', String(filters.size ?? 20))
  return apiRequest<PagedResponse<ServiceRequestDto>>(`/requests?${params.toString()}`, {
    accessToken,
  })
}

export function fetchMyWorkQueue(
  accessToken: string,
  page = 0,
): Promise<PagedResponse<ServiceRequestDto>> {
  return apiRequest<PagedResponse<ServiceRequestDto>>(`/work-queue/mine?page=${page}&size=20`, {
    accessToken,
  })
}

export function fetchRequestById(
  accessToken: string,
  id: string,
): Promise<ServiceRequestDto> {
  return apiRequest<ServiceRequestDto>(`/requests/${id}`, { accessToken })
}

export function createServiceRequest(
  accessToken: string,
  payload: {
    title: string
    description: string
    categoryId: string
    priority: RequestPriority
    submit: boolean
  },
): Promise<ServiceRequestDto> {
  return apiRequest<ServiceRequestDto>('/requests', {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}

export function submitDraftRequest(
  accessToken: string,
  id: string,
  expectedVersion: number,
): Promise<ServiceRequestDto> {
  return apiRequest<ServiceRequestDto>(`/requests/${id}/submit`, {
    method: 'POST',
    accessToken,
    body: JSON.stringify({ expectedVersion }),
  })
}

export function transitionServiceRequest(
  accessToken: string,
  id: string,
  payload: {
    action: TransitionAction
    resolutionSummary?: string
    expectedVersion: number
  },
): Promise<ServiceRequestDto> {
  return apiRequest<ServiceRequestDto>(`/requests/${id}/transition`, {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}

export function assignServiceRequest(
  accessToken: string,
  id: string,
  payload: { assigneeId: string; expectedVersion: number },
): Promise<ServiceRequestDto> {
  return apiRequest<ServiceRequestDto>(`/requests/${id}/assign`, {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}

export function fetchRequestComments(
  accessToken: string,
  id: string,
): Promise<RequestCommentDto[]> {
  return apiRequest<RequestCommentDto[]>(`/requests/${id}/comments`, { accessToken })
}

export function addRequestComment(
  accessToken: string,
  id: string,
  payload: { body: string; visibility: CommentVisibility },
): Promise<RequestCommentDto> {
  return apiRequest<RequestCommentDto>(`/requests/${id}/comments`, {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}
