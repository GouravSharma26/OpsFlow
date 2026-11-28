import { AppShell } from './app/AppShell'
import { AuthProvider, useAuth } from './features/auth/AuthContext'
import { SignInForm } from './features/auth/SignInForm'

function AppContent() {
  const { status } = useAuth()

  if (status === 'loading') {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 text-sm text-slate-600">
        Restoring session...
      </div>
    )
  }

  if (status === 'unauthenticated') {
    return <SignInForm />
  }

  return <AppShell />
}

export function App() {
  return (
    <AuthProvider>
      <AppContent />
    </AuthProvider>
  )
}

export default App
