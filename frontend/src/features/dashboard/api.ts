import { apiRequest } from '../../lib/api'

export interface RequesterDashboardDto {
  openCount: number
  waitingForMeCount: number
  resolvedLast30DaysCount: number
  windowDays: number
}

export interface AgentDashboardDto {
  assignedOpenCount: number
  overdueAssignedCount: number
  resolvedLast30DaysCount: number
  openPriorityBreakdown: Record<string, number>
  windowDays: number
}

export interface ManagerDashboardDto {
  departmentId: string | null
  departmentOpenCount: number
  pendingApprovalCount: number
  overdueCount: number
  slaCompliancePercent: number | null
  slaComplianceDenominator: number
  slaComplianceDefinition: string
  windowDays: number
}

export interface AdminDashboardDto {
  totalRequestsLast30Days: number
  openRequestsCount: number
  statusBreakdown: Record<string, number>
  priorityBreakdown: Record<string, number>
  averageResolutionMinutes: number | null
  slaCompliancePercent: number | null
  slaComplianceDenominator: number
  slaComplianceDefinition: string
  windowDays: number
}

export function fetchRequesterDashboard(accessToken: string): Promise<RequesterDashboardDto> {
  return apiRequest<RequesterDashboardDto>('/dashboard/requester', { accessToken })
}

export function fetchAgentDashboard(accessToken: string): Promise<AgentDashboardDto> {
  return apiRequest<AgentDashboardDto>('/dashboard/agent', { accessToken })
}

export function fetchManagerDashboard(accessToken: string): Promise<ManagerDashboardDto> {
  return apiRequest<ManagerDashboardDto>('/dashboard/manager', { accessToken })
}

export function fetchAdminDashboard(accessToken: string): Promise<AdminDashboardDto> {
  return apiRequest<AdminDashboardDto>('/dashboard/admin', { accessToken })
}
