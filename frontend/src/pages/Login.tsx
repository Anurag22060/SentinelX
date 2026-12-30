import { useCallback, useState, type FormEvent } from 'react'
import { Navigate } from 'react-router-dom'
import { errorMessage } from '../api'
import { useAuth } from '../auth'
import GoogleButton from '../GoogleButton'
import { Button, Field } from '../ui'

export default function Login() {
  const { user, login, loginWithGoogle } = useAuth()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const google = useCallback(async (credential: string) => {
    setError('')
    try {
      await loginWithGoogle(credential)
    } catch (err) {
      setError(errorMessage(err))
    }
  }, [loginWithGoogle])

  if (user) return <Navigate to="/" replace />

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      await login(username.trim(), password)
    } catch (err) {
      setError(errorMessage(err))
      setBusy(false)
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center p-4">
      <form onSubmit={submit} className="glass flex w-full max-w-sm flex-col gap-4 p-7 shadow-2xl">
        <div>
          <h1 className="m-0 text-2xl font-bold"><span className="text-cyan">⛨</span> Sentinel<span className="text-accent">X</span></h1>
          <p className="mt-1 mb-0 text-sm text-muted">Fraud detection &amp; risk management · simulation</p>
        </div>
        <Field label="Username">
          <input className="input" data-testid="login-username" autoComplete="username" required value={username} onChange={(e) => setUsername(e.target.value)} />
        </Field>
        <Field label="Password">
          <input className="input" data-testid="login-password" type="password" autoComplete="current-password" required value={password} onChange={(e) => setPassword(e.target.value)} />
        </Field>
        {error && <p role="alert" className="m-0 text-sm" data-testid="login-error">⚠ {error}</p>}
        <Button type="submit" data-testid="login-submit" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'}</Button>
        <GoogleButton onCredential={google} />
      </form>
    </div>
  )
}
