import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiClientError } from '../../lib/api'
import { useAuth } from '../auth/AuthContext'
import { decideApproval, fetchPendingApprovals } from './api'
import type { ApprovalDecision } from './api'

export function ApprovalsPage() {
  const { accessToken } = useAuth()
  const queryClient = useQueryClient()
  const [comments, setComments] = useState<Record<string, string>>({})
  const [feedback, setFeedback] = useState<string | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  const pendingQuery = useQuery({
    queryKey: ['approvals', 'pending'],
    queryFn: () => fetchPendingApprovals(accessToken!, 0),
    enabled: Boolean(accessToken),
  })

  const decisionMutation = useMutation({
    mutationFn: (vars: {
      requestId: string
      approvalId: string
      decision: ApprovalDecision
      comment?: string
    }) =>
      decideApproval(accessToken!, vars.requestId, vars.approvalId, vars.decision, vars.comment),
    onSuccess: (_res, vars) => {
      setErrorMessage(null)
      setFeedback(`Recorded ${vars.decision} decision.`)
      void queryClient.invalidateQueries({ queryKey: ['approvals'] })
      void queryClient.invalidateQueries({ queryKey: ['requests'] })
    },
    onError: (err) => {
      setFeedback(null)
      setErrorMessage(err instanceof ApiClientError ? err.message : 'Decision failed.')
    },
  })

  return (
    <section className="space-y-4">
      <div>
        <h2 className="text-lg font-semibold text-slate-900">Pending Approvals</h2>
        <p className="text-sm text-slate-600">
          Review and decide active approval stages assigned to you.
        </p>
      </div>

      {feedback && (
        <div
          role="status"
          className="rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-900"
        >
          {feedback}
        </div>
      )}

      {errorMessage && (
        <div
          role="alert"
          className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800"
        >
          {errorMessage}
        </div>
      )}

      {pendingQuery.isLoading ? (
        <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          Loading pending approvals...
        </div>
      ) : pendingQuery.isError ? (
        <div role="alert" className="rounded-lg border border-red-200 bg-red-50 p-6 text-sm text-red-800">
          Failed to load pending approvals.
        </div>
      ) : !pendingQuery.data || pendingQuery.data.items.length === 0 ? (
        <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-600">
          No pending approvals in your queue.
        </div>
      ) : (
        <ul className="space-y-3">
          {pendingQuery.data.items.map((item) => (
            <li
              key={item.approvalId}
              className="rounded-lg border border-slate-200 bg-white p-5 shadow-xs"
            >
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <p className="font-mono text-xs text-slate-500">
                    {item.requestKey} · Stage {item.stageOrder} · {item.priority}
                  </p>
                  <h3 className="mt-1 text-base font-semibold text-slate-900">
                    {item.requestTitle}
                  </h3>
                </div>
                <span className="text-xs text-slate-500">
                  {new Date(item.createdAt).toLocaleString()}
                </span>
              </div>

              <div className="mt-4 flex flex-wrap items-center gap-3">
                <input
                  type="text"
                  aria-label={`Decision comment for ${item.requestKey}`}
                  placeholder="Optional decision comment..."
                  value={comments[item.approvalId] ?? ''}
                  onChange={(e) =>
                    setComments((prev) => ({ ...prev, [item.approvalId]: e.target.value }))
                  }
                  className="min-w-[220px] flex-1 rounded-md border border-slate-300 px-3 py-1.5 text-sm"
                />
                <button
                  type="button"
                  disabled={decisionMutation.isPending}
                  onClick={() =>
                    decisionMutation.mutate({
                      requestId: item.requestId,
                      approvalId: item.approvalId,
                      decision: 'APPROVE',
                      comment: comments[item.approvalId],
                    })
                  }
                  className="rounded-md bg-emerald-700 px-3 py-1.5 text-sm font-medium text-white hover:bg-emerald-800 disabled:opacity-60"
                >
                  Approve
                </button>
                <button
                  type="button"
                  disabled={decisionMutation.isPending}
                  onClick={() =>
                    decisionMutation.mutate({
                      requestId: item.requestId,
                      approvalId: item.approvalId,
                      decision: 'REJECT',
                      comment: comments[item.approvalId],
                    })
                  }
                  className="rounded-md bg-red-700 px-3 py-1.5 text-sm font-medium text-white hover:bg-red-800 disabled:opacity-60"
                >
                  Reject
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
