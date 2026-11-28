import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useAuth } from '../auth/AuthContext'
import { fetchAuditEventDetail, fetchAuditEvents } from './api'

export function AuditLogPage() {
  const { accessToken } = useAuth()
  const [action, setAction] = useState('')
  const [entityType, setEntityType] = useState('')
  const [page, setPage] = useState(0)
  const [selectedId, setSelectedId] = useState<string | null>(null)

  const auditQuery = useQuery({
    queryKey: ['audit', { action, entityType, page }],
    queryFn: () => fetchAuditEvents(accessToken!, { action, entityType, page }),
    enabled: Boolean(accessToken),
  })

  const detailQuery = useQuery({
    queryKey: ['audit-detail', selectedId],
    queryFn: () => fetchAuditEventDetail(accessToken!, selectedId!),
    enabled: Boolean(accessToken) && Boolean(selectedId),
  })

  const data = auditQuery.data

  return (
    <section className="space-y-4">
      <div>
        <h2 className="text-lg font-semibold text-slate-900">Audit Log</h2>
        <p className="text-sm text-slate-600">
          Append-only record of security and workflow events.
        </p>
      </div>

      <div className="flex flex-wrap gap-3 rounded-lg border border-slate-200 bg-white p-4">
        <input
          type="text"
          aria-label="Filter by action"
          placeholder="Action (e.g. REQUEST_CREATED)..."
          value={action}
          onChange={(e) => {
            setAction(e.target.value)
            setPage(0)
          }}
          className="min-w-[200px] flex-1 rounded-md border border-slate-300 px-3 py-1.5 text-sm"
        />
        <input
          type="text"
          aria-label="Filter by entity type"
          placeholder="Entity type (e.g. SERVICE_REQUEST)..."
          value={entityType}
          onChange={(e) => {
            setEntityType(e.target.value)
            setPage(0)
          }}
          className="min-w-[200px] flex-1 rounded-md border border-slate-300 px-3 py-1.5 text-sm"
        />
      </div>

      {auditQuery.isLoading ? (
        <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          Loading audit events...
        </div>
      ) : auditQuery.isError ? (
        <div role="alert" className="rounded-lg border border-red-200 bg-red-50 p-6 text-sm text-red-800">
          Failed to load audit events.
        </div>
      ) : !data || data.items.length === 0 ? (
        <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-600">
          No audit events match the current filters.
        </div>
      ) : (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Timestamp</th>
                <th className="px-4 py-3">Action</th>
                <th className="px-4 py-3">Entity</th>
                <th className="px-4 py-3">Summary</th>
                <th className="px-4 py-3">Detail</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.items.map((item) => (
                <tr key={item.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 text-xs text-slate-500">
                    {new Date(item.createdAt).toLocaleString()}
                  </td>
                  <td className="px-4 py-3 font-mono text-xs text-slate-800">{item.action}</td>
                  <td className="px-4 py-3 text-xs text-slate-600">{item.entityType}</td>
                  <td className="px-4 py-3 text-slate-800">{item.summary}</td>
                  <td className="px-4 py-3">
                    <button
                      type="button"
                      onClick={() => setSelectedId(item.id)}
                      className="text-xs font-medium text-slate-900 underline"
                    >
                      Inspect
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="flex items-center justify-between border-t border-slate-200 px-4 py-3 text-xs text-slate-600">
            <span>
              Page {data.page + 1} of {Math.max(data.totalPages, 1)} ({data.totalItems} total)
            </span>
            <div className="flex gap-2">
              <button
                type="button"
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(p - 1, 0))}
                className="rounded border border-slate-300 px-2.5 py-1 disabled:opacity-50"
              >
                Previous
              </button>
              <button
                type="button"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((p) => p + 1)}
                className="rounded border border-slate-300 px-2.5 py-1 disabled:opacity-50"
              >
                Next
              </button>
            </div>
          </div>
        </div>
      )}

      {selectedId && detailQuery.data && (
        <div className="rounded-lg border border-slate-200 bg-white p-5 shadow-xs">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-semibold text-slate-900">
              Audit Event Detail — {detailQuery.data.action}
            </h3>
            <button
              type="button"
              onClick={() => setSelectedId(null)}
              className="text-xs font-medium text-slate-600 hover:text-slate-900"
            >
              Close
            </button>
          </div>
          <p className="mt-1 font-mono text-xs text-slate-500">
            Correlation ID: {detailQuery.data.correlationId ?? 'N/A'}
          </p>
          <pre className="mt-3 overflow-x-auto rounded bg-slate-50 p-3 text-xs text-slate-800">
            {JSON.stringify(detailQuery.data.changes ?? {}, null, 2)}
          </pre>
        </div>
      )}
    </section>
  )
}
