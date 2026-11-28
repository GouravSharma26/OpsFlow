import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useAuth } from '../auth/AuthContext'
import {
  fetchNotifications,
  markAllNotificationsRead,
  markNotificationRead,
} from './api'

export function NotificationsPage() {
  const { accessToken } = useAuth()
  const queryClient = useQueryClient()

  const notificationsQuery = useQuery({
    queryKey: ['notifications'],
    queryFn: () => fetchNotifications(accessToken!, 0),
    enabled: Boolean(accessToken),
  })

  const markReadMutation = useMutation({
    mutationFn: (id: string) => markNotificationRead(accessToken!, id),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  })

  const markAllMutation = useMutation({
    mutationFn: () => markAllNotificationsRead(accessToken!),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  })

  return (
    <section className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-lg font-semibold text-slate-900">Notifications</h2>
          <p className="text-sm text-slate-600">Updates on approvals, requests, and SLA events.</p>
        </div>
        <button
          type="button"
          disabled={markAllMutation.isPending}
          onClick={() => markAllMutation.mutate()}
          className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
        >
          Mark all read
        </button>
      </div>

      {notificationsQuery.isLoading ? (
        <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          Loading notifications...
        </div>
      ) : notificationsQuery.isError ? (
        <div role="alert" className="rounded-lg border border-red-200 bg-red-50 p-6 text-sm text-red-800">
          Failed to load notifications.
        </div>
      ) : !notificationsQuery.data || notificationsQuery.data.items.length === 0 ? (
        <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-600">
          You have no notifications.
        </div>
      ) : (
        <ul className="space-y-2">
          {notificationsQuery.data.items.map((item) => (
            <li
              key={item.id}
              className={
                item.readAt
                  ? 'rounded-lg border border-slate-200 bg-white p-4'
                  : 'rounded-lg border border-slate-300 bg-slate-50 p-4'
              }
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h3 className="text-sm font-semibold text-slate-900">{item.title}</h3>
                  <p className="mt-1 text-sm text-slate-700">{item.body}</p>
                  <p className="mt-1 text-xs text-slate-500">
                    {new Date(item.createdAt).toLocaleString()}
                  </p>
                </div>
                {!item.readAt && (
                  <button
                    type="button"
                    onClick={() => markReadMutation.mutate(item.id)}
                    className="rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
                  >
                    Mark read
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
