import { useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { api } from '../../shared/api.js'
import { useApi } from '../../shared/useApi.js'
import NotFoundPage from '../../shared/NotFoundPage.jsx'
import TextField from '../../shared/TextField.jsx'
import { validateRegistration } from './validateRegistration.js'

const EMPTY = { fullName: '', email: '', mobile: '' }

export default function RegisterPage() {
  const { eventId } = useParams()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const waitlist = params.get('waitlist') === '1'
  const { data: event, error: loadError, loading } = useApi(`/events/${eventId}`)

  const [form, setForm] = useState(EMPTY)
  const [errors, setErrors] = useState({})
  const [formMessage, setFormMessage] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  if (loading) return <p className="muted">Loading event…</p>
  if (loadError?.status === 404) return <NotFoundPage message="This event does not exist or is not open to the public." />
  if (loadError) return <p className="alert alert--error" role="alert">Could not load this event. Please try again.</p>

  const update = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value })
    if (errors[field]) setErrors({ ...errors, [field]: undefined })
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setFormMessage(null)
    const clientErrors = validateRegistration(form)
    setErrors(clientErrors)
    if (Object.keys(clientErrors).length > 0) return

    setSubmitting(true)
    try {
      const ticket = await api(`/events/${eventId}/registrations`, {
        method: 'POST',
        body: { fullName: form.fullName.trim(), email: form.email.trim(), mobile: form.mobile.trim(), waitlist },
      })
      navigate(`/tickets/${ticket.ticketCode}`, { state: { ticket, contact: form.email.trim(), justRegistered: true } })
    } catch (error) {
      setErrors(error.fieldErrors || {})
      setFormMessage({ code: error.code, text: error.message })
      setSubmitting(false)
    }
  }

  return (
    <section className="narrow">
      <Link to={`/events/${event.id}`} className="back-link">← {event.title}</Link>

      <div className="card">
        <div className="event-summary-bar">
          <div>
            <strong>{event.title}</strong>
            <p className="muted small" style={{ margin: '2px 0 0' }}>
              {event.dateLabel} · {event.timeLabel}
            </p>
          </div>
          <span className={`pill ${waitlist ? 'pill--yellow' : 'pill--blue'}`}>
            {waitlist ? 'Waitlist' : 'Free registration'}
          </span>
        </div>

        <h1 style={{ marginTop: 14 }}>{waitlist ? 'Join the waitlist' : 'Register'}</h1>

        {waitlist && (
          <p className="alert alert--info">This event is full. You will get a waitlist number, and a confirmed ticket if a spot opens.</p>
        )}
        {!event.canRegister && !(waitlist && event.canJoinWaitlist) && (
          <p className="alert alert--error" role="alert">Registration is not open for this event.</p>
        )}

        {formMessage && (
          <div className="alert alert--error" role="alert">
            <p>{formMessage.text}</p>
            {formMessage.code === 'DUPLICATE_EMAIL' && <Link to="/tickets/find">Find my ticket</Link>}
            {formMessage.code === 'EVENT_FULL' && <Link to={`/events/${event.id}/register?waitlist=1`}>Join the waitlist</Link>}
          </div>
        )}

        <form onSubmit={handleSubmit} noValidate className="form">
          <TextField id="fullName" label="Full name" autoComplete="name" value={form.fullName}
            onChange={update('fullName')} error={errors.fullName} />
          <TextField id="email" label="Email" type="email" autoComplete="email" inputMode="email"
            value={form.email} onChange={update('email')} error={errors.email} />
          <TextField id="mobile" label="Mobile number" type="tel" autoComplete="tel" inputMode="numeric"
            maxLength={11} placeholder="09171234567" hint="11 digits, starting with 09"
            value={form.mobile} onChange={update('mobile')} error={errors.mobile} />

          <button type="submit" className="button button--primary button--block"
            disabled={submitting || !(event.canRegister || (waitlist && event.canJoinWaitlist))}>
            {submitting ? 'Sending…' : waitlist ? 'Join the waitlist' : 'Register'}
          </button>
        </form>
      </div>
    </section>
  )
}
