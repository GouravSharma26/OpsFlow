import { useQuery } from '@tanstack/react-query'
import { useAuth } from '../auth/AuthContext'
import {
  fetchAdminDashboard,
  fetchAgentDashboard,
  fetchManagerDashboard,
  fetchRequesterDashboard,
} from './api'

function MetricCard({ label, value, helper }: { label: string; value: string | number; helper?: string }) {
  return (
    <div className="rounded-lg border border-slate-200 bg-white p-5 shadow-xs">
      <p className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</p>
      <p className="mt-2 text-2xl font-semibold text-slate-900">{value}</p>
      {helper && <p className="mt-1 text-xs text-slate-500">{helper}</p>}
    </div>
  )
}

export function DashboardPage() {
  const { accessToken, user } = useAuth()
  const role = user?.role ?? 'REQUESTER'

  const requesterQuery = useQuery({
    queryKey: ['dashboard', 'requester'],
    queryFn: () => fetchRequesterDashboard(accessToken!),
    enabled: Boolean(accessToken) && role === 'REQUESTER',
  })

  const agentQuery = useQuery({
    queryKey: ['dashboard', 'agent'],
    queryFn: () => fetchAgentDashboard(accessToken!),
    enabled: Boolean(accessToken) && role === 'AGENT',
  })

  const managerQuery = useQuery({
    queryKey: ['dashboard', 'manager'],
    queryFn: () => fetchManagerDashboard(accessToken!),
    enabled: Boolean(accessToken) && role === 'MANAGER',
  })

  const adminQuery = useQuery({
    queryKey: ['dashboard', 'admin'],
    queryFn: () => fetchAdminDashboard(accessToken!),
    enabled: Boolean(accessToken) && role === 'ADMIN',
  })

  const activeQuery =
    role === 'ADMIN'
      ? adminQuery
      : role === 'MANAGER'
        ? managerQuery
        : role === 'AGENT'
          ? agentQuery
          : requesterQuery

  if (activeQuery.isLoading) {
    return (
      <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
        Loading operational metrics...
      </div>
    )
  }

  if (activeQuery.isError) {
    return (
      <div role="alert" className="rounded-lg border border-red-200 bg-red-50 p-6 text-sm text-red-800">
        Failed to load dashboard metrics.
      </div>
    )
  }

  return (
    <section className="space-y-6">
      <div>
        <h2 className="text-lg font-semibold text-slate-900">Operational Overview</h2>
        <p className="text-sm text-slate-600">
          Metrics calculated from persisted database records (30-day rolling window where noted).
        </p>
      </div>

      {role === 'REQUESTER' && requesterQuery.data && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <MetricCard label="My Open Requests" value={requesterQuery.data.openCount} />
          <MetricCard label="Awaiting My Response" value={requesterQuery.data.waitingForMeCount} />
          <MetricCard
            label="Resolved (Last 30 Days)"
            value={requesterQuery.data.resolvedLast30DaysCount}
          />
        </div>
      )}

      {role === 'AGENT' && agentQuery.data && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <MetricCard label="Assigned Open" value={agentQuery.data.assignedOpenCount} />
          <MetricCard label="Overdue Assigned" value={agentQuery.data.overdueAssignedCount} />
          <MetricCard
            label="Resolved (Last 30 Days)"
            value={agentQuery.data.resolvedLast30DaysCount}
          />
        </div>
      )}

      {role === 'MANAGER' && managerQuery.data && (
        <div className="space-y-4">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-4">
            <MetricCard label="Department Open" value={managerQuery.data.departmentOpenCount} />
            <MetricCard label="Pending Approvals" value={managerQuery.data.pendingApprovalCount} />
            <MetricCard label="Overdue Requests" value={managerQuery.data.overdueCount} />
            <MetricCard
              label="SLA Compliance (30d)"
              value={
                managerQuery.data.slaCompliancePercent !== null
                  ? `${managerQuery.data.slaCompliancePercent}%`
                  : 'N/A'
              }
              helper={`Denominator: ${managerQuery.data.slaComplianceDenominator} resolved`}
            />
          </div>
          <p className="text-xs text-slate-500">{managerQuery.data.slaComplianceDefinition}</p>
        </div>
      )}

      {role === 'ADMIN' && adminQuery.data && (
        <div className="space-y-4">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-4">
            <MetricCard label="Created (Last 30d)" value={adminQuery.data.totalRequestsLast30Days} />
            <MetricCard label="Open Requests" value={adminQuery.data.openRequestsCount} />
            <MetricCard
              label="Avg Resolution (30d)"
              value={
                adminQuery.data.averageResolutionMinutes !== null
                  ? `${adminQuery.data.averageResolutionMinutes} min`
                  : 'N/A'
              }
            />
            <MetricCard
              label="SLA Compliance (30d)"
              value={
                adminQuery.data.slaCompliancePercent !== null
                  ? `${adminQuery.data.slaCompliancePercent}%`
                  : 'N/A'
              }
              helper={`Denominator: ${adminQuery.data.slaComplianceDenominator} resolved`}
            />
          </div>
          <p className="text-xs text-slate-500">{adminQuery.data.slaComplianceDefinition}</p>
        </div>
      )}
    </section>
  )
}
