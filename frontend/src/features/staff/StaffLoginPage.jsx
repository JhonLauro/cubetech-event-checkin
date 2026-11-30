import { useState } from 'react'
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom'
import TextField from '../../shared/TextField.jsx'
import { useAuth } from './authContext.js'

// Only allow going back to pages inside the staff area (no open redirects).
function safeNext(next) {
  return next && next.startsWith('/staff') && !next.startsWith('//') ? next : '/staff'
}

export default function StaffLoginPage() {
  const { staff, signIn } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const next = safeNext(params.get('next'))

  const [form, setForm] = useState({ username: '', password: '' })
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState(null)
  const [signingIn, setSigningIn] = useState(false)

  if (staff) return <Navigate to={next} replace />

  const update = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value })
    if (errors[field]) setErrors({ ...errors, [field]: undefined })
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setMessage(null)
    const clientErrors = {}
    if (!form.username.trim()) clientErrors.username = 'Enter your username.'
    if (!form.password) clientErrors.password = 'Enter your password.'
    setErrors(clientErrors)
    if (Object.keys(clientErrors).length > 0) return

    setSigningIn(true)
    try {
      await signIn(form.username.trim(), form.password)
      navigate(next, { replace: true })
    } catch (error) {
      setMessage(error.message)
      setForm({ ...form, password: '' })
      setSigningIn(false)
    }
  }

  return (
    <section className="narrow">
      <Link to="/" className="back-link">← All events</Link>
      <div className="card">
        <h1>Staff sign-in</h1>
        <p className="muted">For organizers and door staff.</p>
        {message && <p className="alert alert--error" role="alert">{message}</p>}

        <form onSubmit={handleSubmit} noValidate className="form">
          <TextField id="username" label="Username" autoComplete="username" autoCapitalize="none"
            spellCheck={false} value={form.username} onChange={update('username')} error={errors.username} />
          <TextField id="password" label="Password" type="password" autoComplete="current-password"
            value={form.password} onChange={update('password')} error={errors.password} />
          <button type="submit" className="button button--primary button--block" disabled={signingIn}>
            {signingIn ? 'Signing in…' : 'Sign in'}
          </button>
        </form>
      </div>
    </section>
  )
}
