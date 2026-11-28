import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiClientError } from '../../lib/api'
import { useAuth } from '../auth/AuthContext'
import { createServiceRequest, fetchCategories } from './api'
import type { RequestPriority, ServiceRequestDto } from './types'

interface CreateRequestFormProps {
  onCreated: (created: ServiceRequestDto) => void
  onCancel: () => void
}

export function CreateRequestForm({ onCreated, onCancel }: CreateRequestFormProps) {
  const { accessToken } = useAuth()
  const queryClient = useQueryClient()

  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [priority, setPriority] = useState<RequestPriority>('MEDIUM')
  const [submitImmediately, setSubmitImmediately] = useState(true)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: () => fetchCategories(accessToken!),
    enabled: Boolean(accessToken),
  })

  const createMutation = useMutation({
    mutationFn: () =>
      createServiceRequest(accessToken!, {
        title: title.trim(),
        description: description.trim(),
        categoryId,
        priority,
        submit: submitImmediately,
      }),
    onSuccess: (created) => {
      void queryClient.invalidateQueries({ queryKey: ['requests'] })
      onCreated(created)
    },
    onError: (err) => {
      if (err instanceof ApiClientError) {
        setErrorMessage(err.message)
      } else {
        setErrorMessage('Failed to create service request.')
      }
    },
  })

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const nextErrors: Record<string, string> = {}
    if (!title.trim()) nextErrors.title = 'Title is required.'
    if (!description.trim()) nextErrors.description = 'Description is required.'
    if (!categoryId) nextErrors.categoryId = 'Category is required.'

    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors)
      setErrorMessage(null)
      return
    }

    setFieldErrors({})
    setErrorMessage(null)
    createMutation.mutate()
  }

  return (
    <section
      aria-labelledby="create-request-heading"
      className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs"
    >
      <div className="mb-4 flex items-center justify-between">
        <h2 id="create-request-heading" className="text-lg font-semibold text-slate-900">
          New Service Request
        </h2>
        <button
          type="button"
          onClick={onCancel}
          className="text-sm font-medium text-slate-600 hover:text-slate-900"
        >
          Back to list
        </button>
      </div>

      {errorMessage && (
        <div
          role="alert"
          className="mb-4 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800"
        >
          {errorMessage}
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        <div>
          <label htmlFor="req-title" className="block text-sm font-medium text-slate-700">
            Title
          </label>
          <input
            id="req-title"
            type="text"
            maxLength={160}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            aria-invalid={Boolean(fieldErrors.title)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          {fieldErrors.title && <p className="mt-1 text-xs text-red-700">{fieldErrors.title}</p>}
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="req-category" className="block text-sm font-medium text-slate-700">
              Category
            </label>
            <select
              id="req-category"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              aria-invalid={Boolean(fieldErrors.categoryId)}
              className="mt-1 block w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">Select a category...</option>
              {categoriesQuery.data?.map((cat) => (
                <option key={cat.id} value={cat.id}>
                  {cat.name}
                </option>
              ))}
            </select>
            {fieldErrors.categoryId && (
              <p className="mt-1 text-xs text-red-700">{fieldErrors.categoryId}</p>
            )}
          </div>

          <div>
            <label htmlFor="req-priority" className="block text-sm font-medium text-slate-700">
              Priority
            </label>
            <select
              id="req-priority"
              value={priority}
              onChange={(e) => setPriority(e.target.value as RequestPriority)}
              className="mt-1 block w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
              <option value="CRITICAL">CRITICAL</option>
            </select>
          </div>
        </div>

        <div>
          <label htmlFor="req-description" className="block text-sm font-medium text-slate-700">
            Description
          </label>
          <textarea
            id="req-description"
            rows={4}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            aria-invalid={Boolean(fieldErrors.description)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          {fieldErrors.description && (
            <p className="mt-1 text-xs text-red-700">{fieldErrors.description}</p>
          )}
        </div>

        <div className="flex items-center gap-2">
          <input
            id="req-submit-immediately"
            type="checkbox"
            checked={submitImmediately}
            onChange={(e) => setSubmitImmediately(e.target.checked)}
            className="h-4 w-4 rounded border-slate-300"
          />
          <label htmlFor="req-submit-immediately" className="text-sm text-slate-700">
            Submit immediately (uncheck to save as draft)
          </label>
        </div>

        <div className="flex justify-end gap-3 pt-2">
          <button
            type="button"
            onClick={onCancel}
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={createMutation.isPending}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60"
          >
            {createMutation.isPending
              ? 'Saving...'
              : submitImmediately
                ? 'Submit Request'
                : 'Save Draft'}
          </button>
        </div>
      </form>
    </section>
  )
}
