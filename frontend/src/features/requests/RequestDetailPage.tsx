import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiClientError } from '../../lib/api'
import { fetchUsers } from '../admin/api'
import { fetchRequestApprovals } from '../approvals/api'
import { useAuth } from '../auth/AuthContext'
import {
  addRequestComment,
  assignServiceRequest,
  fetchRequestById,
  fetchRequestComments,
  submitDraftRequest,
  transitionServiceRequest,
} from './api'
import type { CommentVisibility, TransitionAction } from './types'

interface RequestDetailPageProps {
  requestId: string
  onBack: () => void
}

export function RequestDetailPage({ requestId, onBack }: RequestDetailPageProps) {
  const { accessToken, user } = useAuth()
  const queryClient = useQueryClient()

  const [commentBody, setCommentBody] = useState('')
  const [commentVisibility, setCommentVisibility] = useState<CommentVisibility>('REQUESTER_VISIBLE')
  const [resolutionSummary, setResolutionSummary] = useState('')
  const [assigneeId, setAssigneeId] = useState('')
  const [actionError, setActionError] = useState<string | null>(null)

  const requestQuery = useQuery({
    queryKey: ['request', requestId],
    queryFn: () => fetchRequestById(accessToken!, requestId),
    enabled: Boolean(accessToken),
  })

  const commentsQuery = useQuery({
    queryKey: ['request-comments', requestId],
    queryFn: () => fetchRequestComments(accessToken!, requestId),
    enabled: Boolean(accessToken),
  })

  const approvalsQuery = useQuery({
    queryKey: ['request-approvals', requestId],
    queryFn: () => fetchRequestApprovals(accessToken!, requestId),
    enabled: Boolean(accessToken),
  })

  const canAssignRole = user?.role === 'MANAGER' || user?.role === 'ADMIN'
  const agentsQuery = useQuery({
    queryKey: ['assignable-agents'],
    queryFn: () => fetchUsers(accessToken!, { role: 'AGENT', size: 50 }),
    enabled: Boolean(accessToken) && canAssignRole,
  })

  const refreshDetail = () => {
    void queryClient.invalidateQueries({ queryKey: ['request', requestId] })
    void queryClient.invalidateQueries({ queryKey: ['request-comments', requestId] })
    void queryClient.invalidateQueries({ queryKey: ['requests'] })
    void queryClient.invalidateQueries({ queryKey: ['work-queue'] })
  }

  const submitDraftMutation = useMutation({
    mutationFn: (version: number) => submitDraftRequest(accessToken!, requestId, version),
    onSuccess: () => {
      setActionError(null)
      refreshDetail()
    },
    onError: (err) => setActionError(err instanceof ApiClientError ? err.message : 'Submit failed.'),
  })

  const transitionMutation = useMutation({
    mutationFn: (payload: {
      action: TransitionAction
      resolutionSummary?: string
      expectedVersion: number
    }) => transitionServiceRequest(accessToken!, requestId, payload),
    onSuccess: () => {
      setActionError(null)
      setResolutionSummary('')
      refreshDetail()
    },
    onError: (err) =>
      setActionError(err instanceof ApiClientError ? err.message : 'Transition failed.'),
  })

  const commentMutation = useMutation({
    mutationFn: () =>
      addRequestComment(accessToken!, requestId, {
        body: commentBody.trim(),
        visibility: commentVisibility,
      }),
    onSuccess: () => {
      setCommentBody('')
      setActionError(null)
      refreshDetail()
    },
    onError: (err) =>
      setActionError(err instanceof ApiClientError ? err.message : 'Comment failed.'),
  })

  const assignMutation = useMutation({
    mutationFn: (version: number) =>
      assignServiceRequest(accessToken!, requestId, { assigneeId, expectedVersion: version }),
    onSuccess: () => {
      setActionError(null)
      refreshDetail()
    },
    onError: (err) =>
      setActionError(err instanceof ApiClientError ? err.message : 'Assignment failed.'),
  })

  if (requestQuery.isLoading) {
    return <p className="text-sm text-slate-600">Loading request details...</p>
  }

  if (requestQuery.isError || !requestQuery.data) {
    return (
      <div className="rounded-lg border border-red-200 bg-red-50 p-6 text-sm text-red-800">
        <p>Unable to load service request.</p>
        <button type="button" onClick={onBack} className="mt-3 font-medium underline">
          Back to list
        </button>
      </div>
    )
  }

  const req = requestQuery.data
  const canInternal = user?.role !== 'REQUESTER'
  const isOwner = user?.id === req.requesterId
  const isAssignee = user?.id === req.assigneeId

  function handleCommentSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!commentBody.trim()) return
    commentMutation.mutate()
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <button
          type="button"
          onClick={onBack}
          className="text-sm font-medium text-slate-600 hover:text-slate-900"
        >
          ← Back to list
        </button>
        <span className="font-mono text-xs text-slate-500">v{req.version}</span>
      </div>

      {actionError && (
        <div
          role="alert"
          className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800"
        >
          {actionError}
        </div>
      )}

      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="font-mono text-xs font-medium text-slate-500">{req.requestKey}</p>
            <h2 className="mt-1 text-xl font-semibold text-slate-900">{req.title}</h2>
          </div>
          <div className="flex items-center gap-2">
            <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-800">
              {req.priority}
            </span>
            <span className="rounded-full bg-slate-900 px-3 py-1 text-xs font-medium text-white">
              {req.status}
            </span>
          </div>
        </div>

        <p className="mt-4 whitespace-pre-wrap text-sm text-slate-700">{req.description}</p>

        {req.slaDueAt && (
          <p className="mt-3 text-xs text-slate-500">
            SLA Due: <span className="font-medium text-slate-700">{new Date(req.slaDueAt).toLocaleString()}</span>
          </p>
        )}

        {req.resolutionSummary && (
          <div className="mt-4 rounded-md border border-emerald-200 bg-emerald-50 p-4">
            <h3 className="text-xs font-semibold uppercase tracking-wide text-emerald-900">
              Resolution Summary
            </h3>
            <p className="mt-1 text-sm text-emerald-900">{req.resolutionSummary}</p>
          </div>
        )}

        <div className="mt-6 flex flex-wrap gap-2 border-t border-slate-100 pt-4">
          {req.status === 'DRAFT' && isOwner && (
            <button
              type="button"
              onClick={() => submitDraftMutation.mutate(req.version)}
              className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800"
            >
              Submit Draft
            </button>
          )}
          {(req.status === 'APPROVED' || req.status === 'REOPENED') &&
            (isAssignee || user?.role === 'MANAGER' || user?.role === 'ADMIN') && (
              <button
                type="button"
                onClick={() =>
                  transitionMutation.mutate({
                    action: 'START_PROGRESS',
                    expectedVersion: req.version,
                  })
                }
                className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800"
              >
                Start Progress
              </button>
            )}
          {req.status === 'IN_PROGRESS' && (isAssignee || user?.role === 'ADMIN') && (
            <div className="flex flex-wrap items-center gap-2">
              <input
                type="text"
                placeholder="Resolution summary..."
                value={resolutionSummary}
                onChange={(e) => setResolutionSummary(e.target.value)}
                className="rounded-md border border-slate-300 px-3 py-1.5 text-sm"
              />
              <button
                type="button"
                onClick={() =>
                  transitionMutation.mutate({
                    action: 'RESOLVE',
                    resolutionSummary,
                    expectedVersion: req.version,
                  })
                }
                className="rounded-md bg-emerald-700 px-3 py-1.5 text-sm font-medium text-white hover:bg-emerald-800"
              >
                Resolve
              </button>
            </div>
          )}
          {req.status === 'RESOLVED' && (isOwner || user?.role === 'ADMIN') && (
            <button
              type="button"
              onClick={() =>
                transitionMutation.mutate({ action: 'CLOSE', expectedVersion: req.version })
              }
              className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800"
            >
              Close Request
            </button>
          )}
          {canAssignRole &&
            !['DRAFT', 'CLOSED', 'REJECTED', 'CANCELLED'].includes(req.status) && (
              <div className="flex flex-wrap items-center gap-2">
                <select
                  aria-label="Assign agent"
                  value={assigneeId}
                  onChange={(e) => setAssigneeId(e.target.value)}
                  className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm"
                >
                  <option value="">Select agent...</option>
                  {agentsQuery.data?.items.map((agent) => (
                    <option key={agent.id} value={agent.id}>
                      {agent.displayName}
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  disabled={!assigneeId || assignMutation.isPending}
                  onClick={() => assignMutation.mutate(req.version)}
                  className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                >
                  Assign
                </button>
              </div>
            )}
        </div>
      </section>

      {approvalsQuery.data && approvalsQuery.data.length > 0 && (
        <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs">
          <h3 className="text-base font-semibold text-slate-900">Approval Chain</h3>
          <ol className="mt-4 space-y-2">
            {approvalsQuery.data.map((step) => (
              <li
                key={step.id}
                className="flex flex-wrap items-center justify-between gap-2 rounded-md border border-slate-200 bg-slate-50 px-3 py-2 text-sm"
              >
                <div>
                  <span className="font-medium text-slate-900">Stage {step.stageOrder}</span>
                  {step.decisionComment && (
                    <span className="ml-2 text-slate-600">— {step.decisionComment}</span>
                  )}
                </div>
                <span className="rounded-full bg-slate-200 px-2.5 py-0.5 text-xs font-medium text-slate-800">
                  {step.status}
                </span>
              </li>
            ))}
          </ol>
        </section>
      )}

      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs">
        <h3 className="text-base font-semibold text-slate-900">Comments</h3>
        {commentsQuery.isLoading ? (
          <p className="mt-3 text-sm text-slate-500">Loading comments...</p>
        ) : commentsQuery.data && commentsQuery.data.length > 0 ? (
          <ul className="mt-4 space-y-3">
            {commentsQuery.data.map((comment) => (
              <li
                key={comment.id}
                className={
                  comment.visibility === 'INTERNAL'
                    ? 'rounded-md border border-amber-200 bg-amber-50 p-3'
                    : 'rounded-md border border-slate-200 bg-slate-50 p-3'
                }
              >
                <div className="flex items-center justify-between text-xs text-slate-500">
                  <span>{comment.visibility === 'INTERNAL' ? 'Internal Work Note' : 'Comment'}</span>
                  <span>{new Date(comment.createdAt).toLocaleString()}</span>
                </div>
                <p className="mt-1 text-sm text-slate-800">{comment.body}</p>
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-3 text-sm text-slate-500">No comments yet.</p>
        )}

        <form onSubmit={handleCommentSubmit} className="mt-4 space-y-3 border-t border-slate-100 pt-4">
          <div>
            <label htmlFor="comment-body" className="block text-sm font-medium text-slate-700">
              Add a comment
            </label>
            <textarea
              id="comment-body"
              rows={2}
              value={commentBody}
              onChange={(e) => setCommentBody(e.target.value)}
              className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex flex-wrap items-center justify-between gap-3">
            {canInternal ? (
              <select
                aria-label="Comment visibility"
                value={commentVisibility}
                onChange={(e) => setCommentVisibility(e.target.value as CommentVisibility)}
                className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm"
              >
                <option value="REQUESTER_VISIBLE">Requester Visible</option>
                <option value="INTERNAL">Internal Note</option>
              </select>
            ) : (
              <span />
            )}
            <button
              type="submit"
              disabled={commentMutation.isPending || !commentBody.trim()}
              className="rounded-md bg-slate-900 px-4 py-1.5 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60"
            >
              {commentMutation.isPending ? 'Posting...' : 'Post Comment'}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}
