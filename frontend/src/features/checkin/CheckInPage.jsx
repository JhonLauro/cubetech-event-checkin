import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../../shared/api.js'
import { useApi } from '../../shared/useApi.js'
import CheckInResultPanel from './CheckInResultPanel.jsx'
import QrScanner from './QrScanner.jsx'

// Door screen: scan a QR code with the camera or type/paste a ticket code as fallback.
// Camera scans show the result for ~2 seconds and then automatically get ready for the next scan.
export default function CheckInPage() {
  const { eventId } = useParams()
  const { data: event, error: loadError, loading } = useApi(`/staff/events/${eventId}`)

  const [code, setCode] = useState('')
  const [result, setResult] = useState(null)
  const [counts, setCounts] = useState(null)
  const [error, setError] = useState(null)
  const [checking, setChecking] = useState(false)
  const [scanCooldown, setScanCooldown] = useState(false)
  const inputRef = useRef(null)
  const cooldownTimerRef = useRef(null)

  useEffect(() => {
    if (event) setCounts({ checkedIn: event.checkedIn, registered: event.registered })
  }, [event])

  useEffect(() => {
    if (!checking) inputRef.current?.focus()
  }, [checking, event])

  useEffect(() => () => {
    if (cooldownTimerRef.current) clearTimeout(cooldownTimerRef.current)
  }, [])

  const submitTicketCode = useCallback(async (rawCode, { fromCamera = false } = {}) => {
    const ticketCode = rawCode.trim()
    if (!ticketCode) {
      setError('Enter or scan a ticket code.')
      return
    }
    setError(null)
    setChecking(true)
    if (fromCamera) setScanCooldown(true)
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
      if (fromCamera) {
        if (cooldownTimerRef.current) clearTimeout(cooldownTimerRef.current)
        cooldownTimerRef.current = setTimeout(() => setScanCooldown(false), 2000)
      }
    }
  }, [eventId])

  if (loading) return <p className="muted">Loading event…</p>
  if (loadError) return <p className="alert alert--error" role="alert">{loadError.message}</p>

  function handleSubmit(e) {
    e.preventDefault()
    submitTicketCode(code)
  }

  const pct = counts && counts.registered > 0
    ? Math.min(100, Math.round((counts.checkedIn / counts.registered) * 100))
    : 0

  return (
    <section className="narrow">
      <Link to="/staff" className="back-link">← Dashboard</Link>

      <div className="card checkin-summary">
        <div className="event-card__top">
          <div>
            <p className="eyebrow">Door check-in</p>
            <h1 style={{ marginBottom: 4 }}>{event.title}</h1>
            <p className="muted small" style={{ margin: 0 }}>{event.dateLabel} · {event.timeLabel}</p>
          </div>
          {counts && (
            <div className="checkin-summary__count" aria-live="polite">
              <strong>{counts.checkedIn} / {counts.registered}</strong>
              <span className="muted small">checked in</span>
            </div>
          )}
        </div>
        {counts && (
          <div className="progress-track" aria-hidden="true">
            <div className="progress-fill" style={{ width: `${pct}%` }} />
          </div>
        )}
      </div>

      {!event.today && (
        <p className="alert alert--warning" role="alert">
          This event is not today. Check-in only works on the event day ({event.dateLabel}).
        </p>
      )}

      <QrScanner onScan={(scanned) => submitTicketCode(scanned, { fromCamera: true })} paused={checking || scanCooldown} />

      {result && <CheckInResultPanel result={result} />}

      <div className="card" style={{ marginTop: 16 }}>
        <p className="eyebrow">Manual fallback</p>
        <form onSubmit={handleSubmit} className="form checkin-form" style={{ marginTop: 8 }} noValidate>
          <div className={`field${error ? ' field--error' : ''}`}>
            <label htmlFor="ticketCode">Enter or paste ticket code</label>
            <input id="ticketCode" ref={inputRef} value={code} onChange={(e) => setCode(e.target.value)}
              placeholder="e.g. CDM-7K3P9QX2MA" autoComplete="off" autoCapitalize="characters"
              spellCheck={false} enterKeyHint="go" aria-invalid={error ? 'true' : undefined}
              aria-describedby={error ? 'ticketCode-error' : undefined} disabled={checking} />
            {error && <p id="ticketCode-error" className="field__error">{error}</p>}
          </div>
          <button type="submit" className="button button--primary button--block" disabled={checking}>
            {checking ? 'Checking…' : 'Check in'}
          </button>
        </form>
      </div>
    </section>
  )
}
