export type UserRole = 'REQUESTER' | 'AGENT' | 'MANAGER' | 'ADMIN'

export interface AuthUser {
  id: string
  email: string
  displayName: string
  role: UserRole
  departmentId: string | null
  permissions: string[]
}

export interface AuthTokenResponse {
  accessToken: string
  expiresInSeconds: number
  user: AuthUser
}
