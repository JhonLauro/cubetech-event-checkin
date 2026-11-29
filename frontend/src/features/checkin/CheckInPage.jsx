import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../../shared/api.js'
import { useApi } from '../../shared/useApi.js'
import CheckInResultPanel from './CheckInResultPanel.jsx'

// Door screen: type a ticket code (or use a USB/phone scanner that types it and presses Enter).
// After each result the box clears and stays focused, ready for the next person.
export default function CheckInPage() {
  const { eventId } = useParams()
  const { data: event, error: loadError, loading } = useApi(`/staff/events/${eventId}`)

  const [code, setCode] = useState('')
  const [result, setResult] = useState(null)
  const [counts, setCounts] = useState(null)
  const [error, setError] = useState(null)
  const [checking, setChecking] = useState(false)
  const inputRef = useRef(null)

  useEffect(() => {
    if (event) setCounts({ checkedIn: event.checkedIn, registered: event.registered })
  }, [event])

  useEffect(() => {
    if (!checking) inputRef.current?.focus()
  }, [checking, event])

  if (loading) return <p className="muted">Loading event…</p>
  if (loadError) return <p className="alert alert--error" role="alert">{loadError.message}</p>

  async function handleSubmit(e) {
    e.preventDefault()
    const ticketCode = code.trim()
    if (!ticketCode) {
      setError('Enter or scan a ticket code.')
      return
    }
    setError(null)
    setChecking(true)
    try {
      const response = await api(`/staff/events/${eventId}/checkins`, { method: 'POST', body: { ticketCode } })
      setResult(response)
      setCounts({ checkedIn: response.checkedInCount, registered: response.registeredCount })
      setCode('')
    } catch (err) {
      setResult(null)
      setError(err.status === 401 ? 'Your sign-in has expired. Please sign in again.' : err.message)
    } finally {
      setChecking(false)
    }
  }

  return (
    <section className="narrow">
      <Link to="/staff" className="back-link">← Staff</Link>
      <h1>Check-in</h1>
      <p className="checkin-event">
        <strong>{event.title}</strong>
        <span className="muted">{event.dateLabel} · {event.timeLabel}</span>
      </p>

      {counts && (
        <p className="checkin-counter" aria-live="polite">
          <strong>{counts.checkedIn} / {counts.registered}</strong> checked in
        </p>
      )}

      {!event.today && (
        <p className="alert alert--warning" role="alert">
          This event is not today. Check-in only works on the event day ({event.dateLabel}).
        </p>
      )}

      <form onSubmit={handleSubmit} className="form checkin-form" noValidate>
        <div className={`field${error ? ' field--error' : ''}`}>
          <label htmlFor="ticketCode">Ticket code</label>
          <input id="ticketCode" ref={inputRef} value={code} onChange={(e) => setCode(e.target.value)}
            placeholder="Scan or type the code" autoComplete="off" autoCapitalize="characters"
            spellCheck={false} enterKeyHint="go" aria-invalid={error ? 'true' : undefined}
            aria-describedby={error ? 'ticketCode-error' : undefined} disabled={checking} />
          {error && <p id="ticketCode-error" className="field__error">{error}</p>}
        </div>
        <button type="submit" className="button button--primary button--block" disabled={checking}>
          {checking ? 'Checking…' : 'Check in'}
        </button>
      </form>

      {result && <CheckInResultPanel result={result} />}
    </section>
  )
}
