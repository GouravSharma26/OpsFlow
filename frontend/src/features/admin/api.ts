import { apiRequest } from '../../lib/api'
import type { UserRole } from '../auth/types'
import type { CategoryDto, PagedResponse, RequestPriority } from '../requests/types'

export interface UserDto {
  id: string
  email: string
  displayName: string
  role: UserRole
  departmentId: string | null
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface DepartmentDto {
  id: string
  code: string
  name: string
  managerUserId: string | null
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface WorkflowTemplateDto {
  id: string
  name: string
  categoryId: string | null
  version: number
  active: boolean
  createdAt: string
  stages: Array<{
    id: string
    stageOrder: number
    approverRole: string | null
    approverUserId: string | null
    required: boolean
  }>
}

export interface SlaPolicyDto {
  id: string
  name: string
  priority: RequestPriority
  targetResolutionMinutes: number
  escalateAfterMinutes: number | null
  active: boolean
  createdAt: string
  updatedAt: string
}

export function fetchUsers(
  accessToken: string,
  params: { role?: UserRole; page?: number; size?: number } = {},
): Promise<PagedResponse<UserDto>> {
  const qs = new URLSearchParams()
  if (params.role) qs.set('role', params.role)
  qs.set('page', String(params.page ?? 0))
  qs.set('size', String(params.size ?? 50))
  return apiRequest<PagedResponse<UserDto>>(`/users?${qs.toString()}`, { accessToken })
}

export function createUser(
  accessToken: string,
  payload: {
    email: string
    password: string
    displayName: string
    role: UserRole
    departmentId: string | null
    active: boolean
  },
): Promise<UserDto> {
  return apiRequest<UserDto>('/users', {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}

export function updateUser(
  accessToken: string,
  id: string,
  payload: {
    displayName: string
    role: UserRole
    departmentId: string | null
    active: boolean
  },
): Promise<UserDto> {
  return apiRequest<UserDto>(`/users/${id}`, {
    method: 'PATCH',
    accessToken,
    body: JSON.stringify(payload),
  })
}

export function fetchDepartments(accessToken: string): Promise<DepartmentDto[]> {
  return apiRequest<DepartmentDto[]>('/departments', { accessToken })
}

export function createDepartment(
  accessToken: string,
  payload: { code: string; name: string; managerUserId: string | null; active: boolean },
): Promise<DepartmentDto> {
  return apiRequest<DepartmentDto>('/departments', {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}

export function fetchAllCategories(accessToken: string): Promise<Array<CategoryDto & { active?: boolean }>> {
  return apiRequest<Array<CategoryDto & { active?: boolean }>>(
    '/categories?includeInactive=true',
    { accessToken },
  )
}

export function createCategory(
  accessToken: string,
  payload: {
    code: string
    name: string
    description: string
    active: boolean
    requiresApproval: boolean
  },
): Promise<CategoryDto> {
  return apiRequest<CategoryDto>('/categories', {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}

export function fetchWorkflows(accessToken: string): Promise<WorkflowTemplateDto[]> {
  return apiRequest<WorkflowTemplateDto[]>('/workflows', { accessToken })
}

export function createWorkflow(
  accessToken: string,
  payload: {
    name: string
    categoryId: string | null
    active: boolean
    stages: Array<{ approverRole: 'MANAGER' | 'ADMIN'; required: boolean }>
  },
): Promise<WorkflowTemplateDto> {
  return apiRequest<WorkflowTemplateDto>('/workflows', {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}

export function fetchSlaPolicies(accessToken: string): Promise<SlaPolicyDto[]> {
  return apiRequest<SlaPolicyDto[]>('/sla/policies', { accessToken })
}

export function createSlaPolicy(
  accessToken: string,
  payload: {
    name: string
    priority: RequestPriority
    targetResolutionMinutes: number
    escalateAfterMinutes: number | null
  },
): Promise<SlaPolicyDto> {
  return apiRequest<SlaPolicyDto>('/sla/policies', {
    method: 'POST',
    accessToken,
    body: JSON.stringify(payload),
  })
}
