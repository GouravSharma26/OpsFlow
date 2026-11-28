import { apiRequest } from '../../lib/api'
import type { PagedResponse, RequestPriority } from '../requests/types'

export type ApprovalStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SKIPPED'
export type ApprovalDecision = 'APPROVE' | 'REJECT'

export interface PendingApprovalDto {
  approvalId: string
  requestId: string
  requestKey: string
  requestTitle: string
  priority: RequestPriority
  stageOrder: number
  createdAt: string
}

export interface RequestApprovalDto {
  id: string
  requestId: string
  stageOrder: number
  approverId: string
  status: ApprovalStatus
  decisionComment: string | null
  decidedAt: string | null
  createdAt: string
}

export function fetchPendingApprovals(
  accessToken: string,
  page = 0,
): Promise<PagedResponse<PendingApprovalDto>> {
  return apiRequest<PagedResponse<PendingApprovalDto>>(
    `/approvals/pending?page=${page}&size=20`,
    { accessToken },
  )
}

export function fetchRequestApprovals(
  accessToken: string,
  requestId: string,
): Promise<RequestApprovalDto[]> {
  return apiRequest<RequestApprovalDto[]>(`/requests/${requestId}/approvals`, { accessToken })
}

export function decideApproval(
  accessToken: string,
  requestId: string,
  approvalId: string,
  decision: ApprovalDecision,
  comment?: string,
): Promise<RequestApprovalDto> {
  return apiRequest<RequestApprovalDto>(
    `/requests/${requestId}/approvals/${approvalId}/decision`,
    {
      method: 'POST',
      accessToken,
      body: JSON.stringify({ decision, comment: comment?.trim() || undefined }),
    },
  )
}
