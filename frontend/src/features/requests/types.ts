export type RequestPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'

export type RequestStatus =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'PENDING_APPROVAL'
  | 'APPROVED'
  | 'IN_PROGRESS'
  | 'WAITING_FOR_REQUESTER'
  | 'RESOLVED'
  | 'CLOSED'
  | 'REJECTED'
  | 'CANCELLED'
  | 'REOPENED'

export type CommentVisibility = 'REQUESTER_VISIBLE' | 'INTERNAL'

export type TransitionAction =
  | 'START_PROGRESS'
  | 'WAIT_FOR_REQUESTER'
  | 'RESUME_PROGRESS'
  | 'RESOLVE'
  | 'CLOSE'
  | 'REOPEN'
  | 'CANCEL'

export interface CategoryDto {
  id: string
  code: string
  name: string
  description: string | null
  requiresApproval: boolean
}

export interface ServiceRequestDto {
  id: string
  requestKey: string
  title: string
  description: string
  categoryId: string
  priority: RequestPriority
  status: RequestStatus
  requesterId: string
  assigneeId: string | null
  departmentId: string | null
  slaDueAt: string | null
  resolvedAt: string | null
  closedAt: string | null
  resolutionSummary: string | null
  version: number
  createdAt: string
  updatedAt: string
}

export interface RequestCommentDto {
  id: string
  requestId: string
  authorId: string
  body: string
  visibility: CommentVisibility
  createdAt: string
}

export interface PagedResponse<T> {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}
