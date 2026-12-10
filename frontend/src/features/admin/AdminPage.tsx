import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiClientError } from '../../lib/api'
import { useAuth } from '../auth/AuthContext'
import type { UserRole } from '../auth/types'
import type { RequestPriority } from '../requests/types'
import {
  createCategory,
  createDepartment,
  createSlaPolicy,
  createUser,
  createWorkflow,
  fetchAllCategories,
  fetchDepartments,
  fetchSlaPolicies,
  fetchUsers,
  fetchWorkflows,
  updateUser,
} from './api'

type AdminTab = 'users' | 'departments' | 'categories' | 'workflows' | 'sla'

export function AdminPage() {
  const { accessToken } = useAuth()
  const queryClient = useQueryClient()
  const [tab, setTab] = useState<AdminTab>('users')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  // User form state
  const [userEmail, setUserEmail] = useState('')
  const [userName, setUserName] = useState('')
  const [userPassword, setUserPassword] = useState('')
  const [userRole, setUserRole] = useState<UserRole>('REQUESTER')
  const [userDeptId, setUserDeptId] = useState('')

  // Department form state
  const [deptCode, setDeptCode] = useState('')
  const [deptName, setDeptName] = useState('')

  // Category form state
  const [catCode, setCatCode] = useState('')
  const [catName, setCatName] = useState('')
  const [catRequiresApproval, setCatRequiresApproval] = useState(false)

  // Workflow form state
  const [wfName, setWfName] = useState('')
  const [wfCategoryId, setWfCategoryId] = useState('')
  const [wfStageRole, setWfStageRole] = useState<'MANAGER' | 'ADMIN'>('MANAGER')

  // SLA form state
  const [slaName, setSlaName] = useState('')
  const [slaPriority, setSlaPriority] = useState<RequestPriority>('HIGH')
  const [slaMinutes, setSlaMinutes] = useState('480')

  const usersQuery = useQuery({
    queryKey: ['admin', 'users'],
    queryFn: () => fetchUsers(accessToken!),
    enabled: Boolean(accessToken),
  })
  const deptsQuery = useQuery({
    queryKey: ['admin', 'departments'],
    queryFn: () => fetchDepartments(accessToken!),
    enabled: Boolean(accessToken),
  })
  const catsQuery = useQuery({
    queryKey: ['admin', 'categories'],
    queryFn: () => fetchAllCategories(accessToken!),
    enabled: Boolean(accessToken),
  })
  const workflowsQuery = useQuery({
    queryKey: ['admin', 'workflows'],
    queryFn: () => fetchWorkflows(accessToken!),
    enabled: Boolean(accessToken) && tab === 'workflows',
  })
  const slaQuery = useQuery({
    queryKey: ['admin', 'sla'],
    queryFn: () => fetchSlaPolicies(accessToken!),
    enabled: Boolean(accessToken) && tab === 'sla',
  })

  const onErr = (err: unknown) => {
    setMessage(null)
    setError(err instanceof ApiClientError ? err.message : 'Operation failed.')
  }

  const createUserMut = useMutation({
    mutationFn: () =>
      createUser(accessToken!, {
        email: userEmail.trim(),
        password: userPassword,
        displayName: userName.trim(),
        role: userRole,
        departmentId: userDeptId || null,
        active: true,
      }),
    onSuccess: () => {
      setError(null)
      setMessage('User created.')
      setUserEmail('')
      setUserName('')
      setUserPassword('')
      void queryClient.invalidateQueries({ queryKey: ['admin', 'users'] })
    },
    onError: onErr,
  })

  const toggleUserMut = useMutation({
    mutationFn: (u: { id: string; displayName: string; role: UserRole; departmentId: string | null; active: boolean }) =>
      updateUser(accessToken!, u.id, {
        displayName: u.displayName,
        role: u.role,
        departmentId: u.departmentId,
        active: !u.active,
      }),
    onSuccess: () => {
      setError(null)
      setMessage('User status updated.')
      void queryClient.invalidateQueries({ queryKey: ['admin', 'users'] })
    },
    onError: onErr,
  })

  const createDeptMut = useMutation({
    mutationFn: () =>
      createDepartment(accessToken!, {
        code: deptCode.trim(),
        name: deptName.trim(),
        managerUserId: null,
        active: true,
      }),
    onSuccess: () => {
      setError(null)
      setMessage('Department created.')
      setDeptCode('')
      setDeptName('')
      void queryClient.invalidateQueries({ queryKey: ['admin', 'departments'] })
    },
    onError: onErr,
  })

  const createCatMut = useMutation({
    mutationFn: () =>
      createCategory(accessToken!, {
        code: catCode.trim(),
        name: catName.trim(),
        description: '',
        active: true,
        requiresApproval: catRequiresApproval,
      }),
    onSuccess: () => {
      setError(null)
      setMessage('Category created.')
      setCatCode('')
      setCatName('')
      void queryClient.invalidateQueries({ queryKey: ['admin', 'categories'] })
    },
    onError: onErr,
  })

  const createWfMut = useMutation({
    mutationFn: () =>
      createWorkflow(accessToken!, {
        name: wfName.trim(),
        categoryId: wfCategoryId || null,
        active: true,
        stages: [{ approverRole: wfStageRole, required: true }],
      }),
    onSuccess: () => {
      setError(null)
      setMessage('Workflow template created.')
      setWfName('')
      void queryClient.invalidateQueries({ queryKey: ['admin', 'workflows'] })
    },
    onError: onErr,
  })

  const createSlaMut = useMutation({
    mutationFn: () =>
      createSlaPolicy(accessToken!, {
        name: slaName.trim(),
        priority: slaPriority,
        targetResolutionMinutes: Number(slaMinutes) || 480,
        escalateAfterMinutes: Number(slaMinutes) || 480,
      }),
    onSuccess: () => {
      setError(null)
      setMessage('SLA policy saved.')
      setSlaName('')
      void queryClient.invalidateQueries({ queryKey: ['admin', 'sla'] })
    },
    onError: onErr,
  })

  const handleSubmit = (fn: () => void) => (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    fn()
  }

  return (
    <section className="space-y-6">
      <div>
        <h2 className="text-lg font-semibold text-slate-900">Platform Administration</h2>
        <p className="text-sm text-slate-600">
          Manage users, departments, categories, approval workflows, and SLA policies.
        </p>
      </div>

      <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3">
        {(
          [
            ['users', 'Users'],
            ['departments', 'Departments'],
            ['categories', 'Categories'],
            ['workflows', 'Workflows'],
            ['sla', 'SLA Policies'],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => {
              setTab(id)
              setMessage(null)
              setError(null)
            }}
            className={
              tab === id
                ? 'rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white'
                : 'rounded-md bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-100'
            }
          >
            {label}
          </button>
        ))}
      </div>

      {message && (
        <div role="status" className="rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-900">
          {message}
        </div>
      )}
      {error && (
        <div role="alert" className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">
          {error}
        </div>
      )}

      {tab === 'users' && (
        <div className="space-y-4">
          <form onSubmit={handleSubmit(() => createUserMut.mutate())} className="grid grid-cols-1 gap-3 rounded-lg border border-slate-200 bg-white p-4 sm:grid-cols-6">
            <input type="email" required placeholder="Email" value={userEmail} onChange={(e) => setUserEmail(e.target.value)} className="rounded border border-slate-300 px-2.5 py-1.5 text-sm" />
            <input type="text" required placeholder="Display name" value={userName} onChange={(e) => setUserName(e.target.value)} className="rounded border border-slate-300 px-2.5 py-1.5 text-sm" />
            <input type="password" required minLength={8} placeholder="Password (8+ chars)" value={userPassword} onChange={(e) => setUserPassword(e.target.value)} className="rounded border border-slate-300 px-2.5 py-1.5 text-sm" />
            <select value={userRole} onChange={(e) => setUserRole(e.target.value as UserRole)} className="rounded border border-slate-300 bg-white px-2.5 py-1.5 text-sm">
              <option value="REQUESTER">REQUESTER</option>
              <option value="AGENT">AGENT</option>
              <option value="MANAGER">MANAGER</option>
              <option value="ADMIN">ADMIN</option>
            </select>
            <select value={userDeptId} onChange={(e) => setUserDeptId(e.target.value)} className="rounded border border-slate-300 bg-white px-2.5 py-1.5 text-sm">
              <option value="">No department</option>
              {deptsQuery.data?.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </select>
            <button type="submit" disabled={createUserMut.isPending} className="rounded bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800">Create User</button>
          </form>

          <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-2">Email</th>
                  <th className="px-4 py-2">Name</th>
                  <th className="px-4 py-2">Role</th>
                  <th className="px-4 py-2">Status</th>
                  <th className="px-4 py-2">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {usersQuery.data?.items.map((u) => (
                  <tr key={u.id}>
                    <td className="px-4 py-2 font-mono text-xs">{u.email}</td>
                    <td className="px-4 py-2">{u.displayName}</td>
                    <td className="px-4 py-2">{u.role}</td>
                    <td className="px-4 py-2">{u.active ? 'Active' : 'Inactive'}</td>
                    <td className="px-4 py-2">
                      <button type="button" onClick={() => toggleUserMut.mutate(u)} className="text-xs font-medium text-slate-900 underline">
                        {u.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'departments' && (
        <div className="space-y-4">
          <form onSubmit={handleSubmit(() => createDeptMut.mutate())} className="flex flex-wrap gap-3 rounded-lg border border-slate-200 bg-white p-4">
            <input type="text" required placeholder="Code (e.g. HR)" value={deptCode} onChange={(e) => setDeptCode(e.target.value)} className="rounded border border-slate-300 px-3 py-1.5 text-sm" />
            <input type="text" required placeholder="Department name" value={deptName} onChange={(e) => setDeptName(e.target.value)} className="flex-1 rounded border border-slate-300 px-3 py-1.5 text-sm" />
            <button type="submit" disabled={createDeptMut.isPending} className="rounded bg-slate-900 px-4 py-1.5 text-sm font-medium text-white">Add Department</button>
          </form>
          <ul className="divide-y divide-slate-200 rounded-lg border border-slate-200 bg-white">
            {deptsQuery.data?.map((d) => (
              <li key={d.id} className="flex items-center justify-between px-4 py-3 text-sm">
                <span><span className="font-mono text-xs text-slate-500">{d.code}</span> · {d.name}</span>
                <span className="text-xs text-slate-600">{d.active ? 'Active' : 'Inactive'}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      {tab === 'categories' && (
        <div className="space-y-4">
          <form onSubmit={handleSubmit(() => createCatMut.mutate())} className="flex flex-wrap items-center gap-3 rounded-lg border border-slate-200 bg-white p-4">
            <input type="text" required placeholder="Code" value={catCode} onChange={(e) => setCatCode(e.target.value)} className="rounded border border-slate-300 px-3 py-1.5 text-sm" />
            <input type="text" required placeholder="Category name" value={catName} onChange={(e) => setCatName(e.target.value)} className="flex-1 rounded border border-slate-300 px-3 py-1.5 text-sm" />
            <label className="flex items-center gap-2 text-sm text-slate-700">
              <input type="checkbox" checked={catRequiresApproval} onChange={(e) => setCatRequiresApproval(e.target.checked)} />
              Requires approval
            </label>
            <button type="submit" disabled={createCatMut.isPending} className="rounded bg-slate-900 px-4 py-1.5 text-sm font-medium text-white">Add Category</button>
          </form>
          <ul className="divide-y divide-slate-200 rounded-lg border border-slate-200 bg-white">
            {catsQuery.data?.map((c) => (
              <li key={c.id} className="flex items-center justify-between px-4 py-3 text-sm">
                <span><span className="font-mono text-xs text-slate-500">{c.code}</span> · {c.name}</span>
                <span className="text-xs text-slate-600">{c.requiresApproval ? 'Approval Required' : 'Direct'}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      {tab === 'workflows' && (
        <div className="space-y-4">
          <form onSubmit={handleSubmit(() => createWfMut.mutate())} className="flex flex-wrap items-center gap-3 rounded-lg border border-slate-200 bg-white p-4">
            <input type="text" required placeholder="Workflow name" value={wfName} onChange={(e) => setWfName(e.target.value)} className="flex-1 rounded border border-slate-300 px-3 py-1.5 text-sm" />
            <select value={wfCategoryId} onChange={(e) => setWfCategoryId(e.target.value)} className="rounded border border-slate-300 bg-white px-3 py-1.5 text-sm">
              <option value="">Any category</option>
              {catsQuery.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            <select value={wfStageRole} onChange={(e) => setWfStageRole(e.target.value as 'MANAGER' | 'ADMIN')} className="rounded border border-slate-300 bg-white px-3 py-1.5 text-sm">
              <option value="MANAGER">Stage 1: MANAGER</option>
              <option value="ADMIN">Stage 1: ADMIN</option>
            </select>
            <button type="submit" disabled={createWfMut.isPending} className="rounded bg-slate-900 px-4 py-1.5 text-sm font-medium text-white">Create Workflow</button>
          </form>
          <ul className="divide-y divide-slate-200 rounded-lg border border-slate-200 bg-white">
            {workflowsQuery.data?.map((w) => (
              <li key={w.id} className="flex items-center justify-between px-4 py-3 text-sm">
                <span>{w.name} <span className="font-mono text-xs text-slate-500">v{w.version}</span> ({w.stages.length} stage{w.stages.length === 1 ? '' : 's'})</span>
                <span className="text-xs text-slate-600">{w.active ? 'Active' : 'Inactive'}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      {tab === 'sla' && (
        <div className="space-y-4">
          <form onSubmit={handleSubmit(() => createSlaMut.mutate())} className="flex flex-wrap items-center gap-3 rounded-lg border border-slate-200 bg-white p-4">
            <input type="text" required placeholder="Policy name" value={slaName} onChange={(e) => setSlaName(e.target.value)} className="flex-1 rounded border border-slate-300 px-3 py-1.5 text-sm" />
            <select value={slaPriority} onChange={(e) => setSlaPriority(e.target.value as RequestPriority)} className="rounded border border-slate-300 bg-white px-3 py-1.5 text-sm">
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
              <option value="CRITICAL">CRITICAL</option>
            </select>
            <input type="number" min={1} required value={slaMinutes} onChange={(e) => setSlaMinutes(e.target.value)} className="w-28 rounded border border-slate-300 px-3 py-1.5 text-sm" />
            <button type="submit" disabled={createSlaMut.isPending} className="rounded bg-slate-900 px-4 py-1.5 text-sm font-medium text-white">Save Policy</button>
          </form>
          <ul className="divide-y divide-slate-200 rounded-lg border border-slate-200 bg-white">
            {slaQuery.data?.map((p) => (
              <li key={p.id} className="flex items-center justify-between px-4 py-3 text-sm">
                <span>{p.priority} — {p.name} ({p.targetResolutionMinutes} min)</span>
                <span className="text-xs text-slate-600">{p.active ? 'Active' : 'Inactive'}</span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </section>
  )
}
