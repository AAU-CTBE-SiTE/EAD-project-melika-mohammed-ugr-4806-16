import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router'
import { ApiError, login } from '../api.ts'
import AuthLayout from '../components/AuthLayout.tsx'
import { ErrorMessage } from '../components/States.tsx'
import TextField from '../components/TextField.tsx'
import { getUser, homePath, saveToken } from '../session.ts'

export default function LoginPage() {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  // "from" comes from the route guard, and "registered" from the register page.
  const { from, registered } = useLocation().state ?? {}
  const [username, setUsername] = useState<string>(registered ?? '')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<ApiError>()
  const [sending, setSending] = useState(false)

  if (getUser()) return <Navigate to={from ?? homePath()} replace />

  async function handleSubmit(event: FormEvent) {
    event.preventDefault() // Without this the browser reloads the page.
    setSending(true)
    setError(undefined)
    try {
      const { token } = await login(username, password)
      saveToken(token)
      navigate(from ?? homePath(), { replace: true })
    } catch (problem) {
      setError(problem as ApiError)
      setSending(false)
    }
  }

  return (
    <AuthLayout>
      <title>Log in · Equb Manager</title>
      {/* noValidate: the browser does not check the fields, so the backend's own messages are shown. */}
      <form className="card" onSubmit={handleSubmit} noValidate>
        <h1>Log in</h1>
        {registered && !error && <p className="notice" role="status">Your account is ready. Log in to start.</p>}
        {params.get('reason') === 'expired' && !error && (
          <p className="notice" role="status">Your session has ended. Log in again.</p>
        )}
        {error && <ErrorMessage message={error.message} />}

        <TextField
          label="Username"
          name="username"
          autoComplete="username"
          autoCapitalize="none"
          value={username}
          onChange={(event) => setUsername(event.target.value)}
          error={error?.fieldErrors.username}
        />
        <TextField
          label="Password"
          name="password"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          error={error?.fieldErrors.password}
        />
        <button className="button" disabled={sending}>
          {sending ? 'Logging in…' : 'Log in'}
        </button>
        <p>
          New here? <Link to="/register">Create an account</Link>
        </p>
      </form>
    </AuthLayout>
  )
}
