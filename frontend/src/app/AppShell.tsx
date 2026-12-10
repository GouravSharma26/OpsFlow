import { useState } from 'react'
import { AdminPage } from '../features/admin/AdminPage'
import { ApprovalsPage } from '../features/approvals/ApprovalsPage'
import { AuditLogPage } from '../features/audit/AuditLogPage'
import { useAuth } from '../features/auth/AuthContext'
import type { UserRole } from '../features/auth/types'
import { DashboardPage } from '../features/dashboard/DashboardPage'
import { NotificationsPage } from '../features/notifications/NotificationsPage'
import { RequestsPage } from '../features/requests/RequestsPage'
import { WorkQueuePage } from '../features/requests/WorkQueuePage'

interface NavItem {
  id: string
  label: string
  roles: UserRole[]
}

const NAV_ITEMS: NavItem[] = [
  { id: 'overview', label: 'Overview', roles: ['REQUESTER', 'AGENT', 'MANAGER', 'ADMIN'] },
  { id: 'my-requests', label: 'My Requests', roles: ['REQUESTER', 'AGENT', 'MANAGER', 'ADMIN'] },
  { id: 'work-queue', label: 'Work Queue', roles: ['AGENT', 'MANAGER', 'ADMIN'] },
  { id: 'approvals', label: 'Approvals', roles: ['MANAGER', 'ADMIN'] },
  { id: 'notifications', label: 'Notifications', roles: ['REQUESTER', 'AGENT', 'MANAGER', 'ADMIN'] },
  { id: 'audit', label: 'Audit Log', roles: ['ADMIN'] },
  { id: 'admin', label: 'Administration', roles: ['ADMIN'] },
]

export function AppShell() {
  const { user, logout } = useAuth()
  const [activeSection, setActiveSection] = useState('overview')

  if (!user) {
    return null
  }

  const visibleNav = NAV_ITEMS.filter((item) => item.roles.includes(user.role))
  const currentItem = visibleNav.find((item) => item.id === activeSection) ?? visibleNav[0]

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-4">
          <div className="flex items-center gap-3">
            <span className="inline-flex h-8 w-8 items-center justify-center rounded-md bg-slate-900 text-sm font-semibold text-white">
              OF
            </span>
            <div>
              <h1 className="text-base font-semibold text-slate-900">OpsFlow</h1>
              <p className="text-xs text-slate-500">Enterprise Workflow Platform</p>
            </div>
          </div>

          <div className="flex items-center gap-4">
            <div className="text-right">
              <p className="text-sm font-medium text-slate-900">{user.displayName}</p>
              <p className="text-xs text-slate-500">{user.role}</p>
            </div>
            <button
              type="button"
              onClick={() => void logout()}
              className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-slate-900"
            >
              Sign out
            </button>
          </div>
        </div>

        <nav aria-label="Primary" className="mx-auto flex max-w-6xl gap-2 overflow-x-auto px-6 pb-3">
          {visibleNav.map((item) => {
            const isActive = item.id === currentItem.id
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveSection(item.id)}
                aria-current={isActive ? 'page' : undefined}
                className={
                  isActive
                    ? 'rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white'
                    : 'rounded-md px-3 py-1.5 text-sm font-medium text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }
              >
                {item.label}
              </button>
            )
          })}
        </nav>
      </header>

      <main className="mx-auto max-w-6xl px-6 py-8">
          {
            currentItem.id === 'overview' ? (
              <DashboardPage />
            ) : currentItem.id === 'my-requests' ? (
              <RequestsPage />
            ) : currentItem.id === 'work-queue' ? (
              <WorkQueuePage />
            ) : currentItem.id === 'approvals' ? (
              <ApprovalsPage />
            ) : currentItem.id === 'notifications' ? (
              <NotificationsPage />
            ) : currentItem.id === 'audit' ? (
              <AuditLogPage />
            ) : currentItem.id === 'admin' ? (
              <AdminPage />
            ) : (
              <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs">
                <h2 className="text-lg font-semibold text-slate-900">{currentItem.label}</h2>
                <p className="mt-2 text-sm text-slate-600">
                  Signed in as <span className="font-medium text-slate-900">{user.email}</span> ({user.role}).
                  Feature modules for this section will be enabled in upcoming phases.
                </p>
              </section>
            )
          }
      </main>
    </div>
  )
}
