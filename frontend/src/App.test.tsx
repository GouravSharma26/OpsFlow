import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App'

function renderApp() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <App />
    </QueryClientProvider>,
  )
}

describe('App authentication and service request navigation', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    document.cookie = 'opsflow_csrf=; Max-Age=0; path=/'
  })

  it('validates sign-in form fields before submitting', () => {
    renderApp()

    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(screen.getByText('Email is required.')).toBeInTheDocument()
    expect(screen.getByText('Password is required.')).toBeInTheDocument()
  })

  it('signs in, shows role-aware navigation, and opens My Requests', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch')
    fetchMock.mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          accessToken: 'in-memory-jwt',
          expiresInSeconds: 900,
          user: {
            id: '20000000-0000-0000-0000-000000000001',
            email: 'requester@opsflow.local',
            displayName: 'Avery Requester',
            role: 'REQUESTER',
            departmentId: null,
            permissions: ['requests:create'],
          },
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    )
    fetchMock.mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          openCount: 1,
          waitingForMeCount: 0,
          resolvedLast30DaysCount: 0,
          windowDays: 30,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    )
    fetchMock.mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          items: [
            {
              id: 'req-1',
              requestKey: 'OPS-2026-00001',
              title: 'Laptop replacement',
              description: 'Broken screen',
              categoryId: 'cat-1',
              priority: 'HIGH',
              status: 'APPROVED',
              requesterId: '20000000-0000-0000-0000-000000000001',
              assigneeId: null,
              departmentId: null,
              slaDueAt: null,
              resolvedAt: null,
              closedAt: null,
              resolutionSummary: null,
              version: 0,
              createdAt: '2026-11-28T00:00:00Z',
              updatedAt: '2026-11-28T00:00:00Z',
            },
          ],
          page: 0,
          size: 20,
          totalItems: 1,
          totalPages: 1,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    )

    renderApp()

    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: 'requester@opsflow.local' },
    })
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'OpsFlowLocal!2026' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    await waitFor(() => {
      expect(screen.getByText('Avery Requester')).toBeInTheDocument()
    })

    expect(screen.queryByRole('button', { name: 'Work Queue' })).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'My Requests' }))

    await waitFor(() => {
      expect(screen.getByText('OPS-2026-00001')).toBeInTheDocument()
    })
    expect(screen.getByText('Laptop replacement')).toBeInTheDocument()
  })

  it('shows Administration tab for ADMIN and renders Platform Administration', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch')
    fetchMock.mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          accessToken: 'admin-jwt',
          expiresInSeconds: 900,
          user: {
            id: '20000000-0000-0000-0000-000000000004',
            email: 'admin@opsflow.local',
            displayName: 'Casey Admin',
            role: 'ADMIN',
            departmentId: null,
            permissions: ['users:manage'],
          },
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    )
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          items: [],
          page: 0,
          size: 20,
          totalItems: 0,
          totalPages: 0,
          totalRequestsLast30Days: 0,
          openRequestsCount: 0,
          statusBreakdown: {},
          priorityBreakdown: {},
          averageResolutionMinutes: null,
          slaCompliancePercent: null,
          slaComplianceDenominator: 0,
          slaComplianceDefinition: '30d',
          windowDays: 30,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    )

    renderApp()

    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: 'admin@opsflow.local' },
    })
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'OpsFlowLocal!2026' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    await waitFor(() => {
      expect(screen.getByRole('button', { name: 'Administration' })).toBeInTheDocument()
    })

    fireEvent.click(screen.getByRole('button', { name: 'Administration' }))

    await waitFor(() => {
      expect(screen.getByText('Platform Administration')).toBeInTheDocument()
    })
  })
})
