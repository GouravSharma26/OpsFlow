import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useAuth } from '../auth/AuthContext'
import { fetchMyWorkQueue } from './api'
import { RequestDetailPage } from './RequestDetailPage'

export function WorkQueuePage() {
  const { accessToken } = useAuth()
  const [selectedId, setSelectedId] = useState<string | null>(null)

  const queueQuery = useQuery({
    queryKey: ['work-queue', 'mine'],
    queryFn: () => fetchMyWorkQueue(accessToken!, 0),
    enabled: Boolean(accessToken) && !selectedId,
  })

  if (selectedId) {
    return <RequestDetailPage requestId={selectedId} onBack={() => setSelectedId(null)} />
  }

  return (
    <section className="space-y-4">
      <div>
        <h2 className="text-lg font-semibold text-slate-900">My Work Queue</h2>
        <p className="text-sm text-slate-600">Requests currently assigned to you.</p>
      </div>

      {queueQuery.isLoading ? (
        <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          Loading work queue...
        </div>
      ) : queueQuery.isError ? (
        <div role="alert" className="rounded-lg border border-red-200 bg-red-50 p-6 text-sm text-red-800">
          Failed to load work queue.
        </div>
      ) : !queueQuery.data || queueQuery.data.items.length === 0 ? (
        <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-600">
          Your assigned queue is empty.
        </div>
      ) : (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Key</th>
                <th className="px-4 py-3">Title</th>
                <th className="px-4 py-3">Priority</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {queueQuery.data.items.map((item) => (
                <tr key={item.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-mono text-xs">
                    <button
                      type="button"
                      onClick={() => setSelectedId(item.id)}
                      className="font-medium text-slate-900 underline-offset-2 hover:underline"
                    >
                      {item.requestKey}
                    </button>
                  </td>
                  <td className="px-4 py-3 font-medium text-slate-900">{item.title}</td>
                  <td className="px-4 py-3 text-slate-700">{item.priority}</td>
                  <td className="px-4 py-3">
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-800">
                      {item.status}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
