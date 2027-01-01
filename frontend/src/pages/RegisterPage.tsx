import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router'
import { ApiError, register } from '../api.ts'
import AuthLayout from '../components/AuthLayout.tsx'
import { ErrorMessage } from '../components/States.tsx'
import TextField from '../components/TextField.tsx'
import { getUser, homePath } from '../session.ts'

export default function RegisterPage() {
  const navigate = useNavigate()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<ApiError>()
  const [sending, setSending] = useState(false)

  if (getUser()) return <Navigate to={homePath()} replace />

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSending(true)
    setError(undefined)
    try {
      await register(username, password)
      // The login page shows a welcome line and fills in the username.
      navigate('/login', { state: { registered: username } })
    } catch (problem) {
      setError(problem as ApiError)
      setSending(false)
    }
  }

  return (
    <AuthLayout>
      <title>Create an account · Equb Manager</title>
      <form className="card" onSubmit={handleSubmit} noValidate>
        <h1>Create an account</h1>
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
        {/* The backend checks the password in two places, so its error can have two names. */}
        <TextField
          label="Password (at least 8 characters)"
          name="password"
          type="password"
          autoComplete="new-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          error={error?.fieldErrors.password ?? error?.fieldErrors.passwordWithinBcryptLimit}
        />
        <button className="button" disabled={sending}>
          {sending ? 'Creating…' : 'Create account'}
        </button>
        <p>
          Already have an account? <Link to="/login">Log in</Link>
        </p>
      </form>
    </AuthLayout>
  )
}
