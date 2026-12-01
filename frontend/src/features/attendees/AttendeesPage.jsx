import { useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../../shared/api.js'
import { useApi } from '../../shared/useApi.js'
import { useAuth } from '../staff/authContext.js'

const STATUS = {
  CONFIRMED: { label: 'Confirmed', tone: 'blue' },
  CHECKED_IN: { label: 'Checked in', tone: 'green' },
  WAITLISTED: { label: 'Waitlisted', tone: 'yellow' },
  CANCELLED: { label: 'Cancelled', tone: 'red' },
}

const STATUS_FILTERS = [
  { id: 'ALL', label: 'All' },
  { id: 'CONFIRMED', label: 'Confirmed' },
  { id: 'CHECKED_IN', label: 'Checked in' },
  { id: 'WAITLISTED', label: 'Waitlisted' },
  { id: 'CANCELLED', label: 'Cancelled' },
]

// Staff view of everyone registered for one event: totals, status filters, search, actions, CSV export and activity.
export default function AttendeesPage() {
  const { eventId } = useParams()
  const { staff } = useAuth()
  const isOrganizer = staff.role === 'ORGANIZER'
  const { data, error, loading, reload } = useApi(`/staff/events/${eventId}/attendees`)
  const activity = useApi(`/staff/events/${eventId}/activity`)
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [notice, setNotice] = useState(null)
  const [busy, setBusy] = useState(false)

  const statusCounts = useMemo(() => {
    const list = data?.attendees ?? []
    return {
      ALL: list.length,
      CONFIRMED: list.filter((a) => a.status === 'CONFIRMED').length,
      CHECKED_IN: list.filter((a) => a.status === 'CHECKED_IN').length,
      WAITLISTED: list.filter((a) => a.status === 'WAITLISTED').length,
      CANCELLED: list.filter((a) => a.status === 'CANCELLED').length,
    }
  }, [data])

  const rows = useMemo(() => {
    if (!data) return []
    const q = query.trim().toLowerCase()
    return data.attendees.filter((a) => {
      if (statusFilter !== 'ALL' && a.status !== statusFilter) return false
      if (!q) return true
      return a.fullName.toLowerCase().includes(q) || a.ticketCode.toLowerCase().includes(q)
    })
  }, [data, query, statusFilter])

  if (loading) return <p className="muted">Loading attendees…</p>
  if (error) return <p className="alert alert--error" role="alert">{error.message}</p>

  const waitlisted = data.attendees.filter((a) => a.status === 'WAITLISTED').length
  const spotFree = data.registered < data.capacity

  async function run(path, confirmText) {
    if (confirmText && !window.confirm(confirmText)) return
    setBusy(true)
    setNotice(null)
    try {
      const result = await api(path, { method: 'POST' })
      setNotice({ tone: 'success', text: result.message })
    } catch (err) {
      setNotice({ tone: 'error', text: err.message })
    } finally {
      setBusy(false)
      reload()
      activity.reload()
    }
  }

  return (
    <section className="wide">
      <Link to="/staff" className="back-link">← Dashboard</Link>
      <div className="page-head">
        <div>
          <h1>Attendees</h1>
          <p className="checkin-event">
            <strong>{data.eventTitle}</strong>
            <span className="muted">{data.dateLabel} · {data.timeLabel}</span>
          </p>
        </div>
        <div className="button-row">
          <a href={`/api/staff/events/${eventId}/attendees.csv`} className="button button--secondary button--small" download>
            Export CSV
          </a>
          <Link to={`/staff/events/${eventId}/checkin`} className="button button--primary button--small">Go to check-in</Link>
        </div>
      </div>

      <div className="totals">
        <Total value={`${data.registered} / ${data.capacity}`} label="registered / capacity" />
        <Total value={`${data.checkedIn} / ${data.registered}`} label="checked in / registered" />
        <Total value={waitlisted} label="on the waitlist" />
        <Total value={data.attendees.filter((a) => a.status === 'CANCELLED').length} label="cancelled" />
      </div>

      {notice && <p className={`alert alert--${notice.tone}`} role="status">{notice.text}</p>}

      {isOrganizer && waitlisted > 0 && (
        <div className="alert alert--info waitlist-banner">
          <p>
            <strong>{waitlisted} {waitlisted === 1 ? 'person is' : 'people are'} on the waitlist.</strong>{' '}
            {spotFree ? 'A spot is free and ready to promote.' : 'No spot is free yet.'}
          </p>
          <button type="button" className="button button--primary button--small"
            disabled={busy || !spotFree} onClick={() => run(`/staff/events/${eventId}/waitlist/promote`)}>
            Promote first on waitlist
          </button>
        </div>
      )}

      <div className="card toolbar-card">
        <div className="filter-pills" role="tablist" aria-label="Filter attendees by status" style={{ width: '100%' }}>
          {STATUS_FILTERS.map((f) => (
            <button
              key={f.id}
              type="button"
              role="tab"
              aria-selected={statusFilter === f.id}
              className={`filter-pill${statusFilter === f.id ? ' filter-pill--active' : ''}`}
              onClick={() => setStatusFilter(f.id)}
            >
              <span>{f.label}</span>
              <span className="filter-pill__count">{statusCounts[f.id]}</span>
            </button>
          ))}
        </div>
        <div className="field" style={{ flex: 1, minWidth: 220 }}>
          <label htmlFor="search">Search by name or ticket code</label>
          <input id="search" type="search" value={query} onChange={(e) => setQuery(e.target.value)}
            placeholder="e.g. Maria or CDM-7K3P" autoComplete="off" />
        </div>
        <p className="muted small toolbar-card__count" aria-live="polite">
          Showing <strong>{rows.length}</strong> of {data.attendees.length}
        </p>
      </div>

      {rows.length === 0 ? (
        <p className="empty-state muted">{data.attendees.length === 0 ? 'No one has registered yet.' : 'No matches.'}</p>
      ) : (
        <div className="table-wrap">
          <table className="attendee-table">
            <thead>
              <tr>
                <th scope="col">Name</th>
                <th scope="col">Email</th>
                <th scope="col">Mobile</th>
                <th scope="col">Ticket code</th>
                <th scope="col">Registered at</th>
                <th scope="col">Status</th>
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((a) => (
                <tr key={a.id}>
                  <td data-label="Name"><strong>{a.fullName}</strong></td>
                  <td data-label="Email">{a.email}</td>
                  <td data-label="Mobile">{a.mobile}</td>
                  <td data-label="Ticket code" className="mono">{a.ticketCode}</td>
                  <td data-label="Registered at">{a.registeredAt}</td>
                  <td data-label="Status">
                    <span className={`pill pill--${STATUS[a.status].tone}`}>{STATUS[a.status].label}</span>
                    {a.checkedInAt && <span className="muted small"> {a.checkedInAt}</span>}
                  </td>
                  <td data-label="Actions">
                    <span className="button-row">
                      {a.status === 'CHECKED_IN' && (
                        <button type="button" className="button button--secondary button--small" disabled={busy}
                          onClick={() => run(`/staff/registrations/${a.id}/undo-checkin`, `Undo the check-in for ${a.fullName}?`)}>
                          Undo check-in
                        </button>
                      )}
                      {isOrganizer && (a.status === 'CONFIRMED' || a.status === 'WAITLISTED') && (
                        <button type="button" className="button button--danger button--small" disabled={busy}
                          onClick={() => run(`/staff/registrations/${a.id}/cancel`, `Cancel ${a.fullName}'s registration? This frees one spot.`)}>
                          Cancel
                        </button>
                      )}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <h2 className="section-title">Activity</h2>
      {activity.data && activity.data.length === 0 && <p className="muted">No staff actions yet.</p>}
      {activity.data && activity.data.length > 0 && (
        <ul className="activity">
          {activity.data.map((entry) => (
            <li key={entry.id}>
              <strong>{entry.by}</strong> · {entry.details}
              <span className="muted small"> · {entry.at}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

function Total({ value, label }) {
  return (
    <div className="total">
      <span className="total__value">{value}</span>
      <span className="total__label">{label}</span>
    </div>
  )
}
