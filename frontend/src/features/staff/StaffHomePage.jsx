import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useApi } from '../../shared/useApi.js'
import DateTile from '../events/DateTile.jsx'
import { useAuth } from './authContext.js'

const STATUS = {
  DRAFT: { label: 'Draft', tone: 'grey' },
  PUBLISHED: { label: 'Published', tone: 'blue' },
  CLOSED: { label: 'Closed', tone: 'red' },
}

const FILTERS = [
  { id: 'ALL', label: 'All' },
  { id: 'PUBLISHED', label: 'Published' },
  { id: 'DRAFT', label: 'Draft' },
  { id: 'CLOSED', label: 'Closed' },
]

// Staff dashboard: KPI summary, status filter pills, and per-event stats & actions.
export default function StaffHomePage() {
  const { staff } = useAuth()
  const { data: events, error, loading } = useApi('/staff/events')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const isOrganizer = staff.role === 'ORGANIZER'

  const summary = useMemo(() => {
    const list = events ?? []
    return {
      totalEvents: list.length,
      confirmed: list.reduce((sum, e) => sum + e.registered, 0),
      checkedIn: list.reduce((sum, e) => sum + e.checkedIn, 0),
      waitlisted: list.reduce((sum, e) => sum + e.waitlisted, 0),
      byStatus: {
        ALL: list.length,
        PUBLISHED: list.filter((e) => e.status === 'PUBLISHED').length,
        DRAFT: list.filter((e) => e.status === 'DRAFT').length,
        CLOSED: list.filter((e) => e.status === 'CLOSED').length,
      },
    }
  }, [events])

  const filtered = useMemo(() => {
    const list = events ?? []
    if (statusFilter === 'ALL') return list
    return list.filter((e) => e.status === statusFilter)
  }, [events, statusFilter])

  const upcoming = filtered.filter((e) => !e.ended)
  const past = filtered.filter((e) => e.ended)

  return (
    <section className="wide">
      <div className="page-head">
        <div>
          <p className="eyebrow">Staff workspace</p>
          <h1>Dashboard</h1>
          <p className="muted staff-user-line">
            <span>Signed in as <strong>{staff.name}</strong></span>
            <span className={`pill ${isOrganizer ? 'pill--blue' : 'pill--grey'}`}>
              {isOrganizer ? 'Organizer' : 'Door staff'}
            </span>
          </p>
        </div>
        {isOrganizer && <Link to="/staff/events/new" className="button button--primary">+ New event</Link>}
      </div>

      {events && (
        <>
          <div className="totals">
            <div className="total">
              <span className="total__value">{summary.totalEvents}</span>
              <span className="total__label">total events</span>
            </div>
            <div className="total">
              <span className="total__value">{summary.confirmed}</span>
              <span className="total__label">total confirmed</span>
            </div>
            <div className="total">
              <span className="total__value">{summary.checkedIn}</span>
              <span className="total__label">checked in</span>
            </div>
            <div className="total">
              <span className="total__value">{summary.waitlisted}</span>
              <span className="total__label">on waitlist</span>
            </div>
          </div>

          <div className="card filter-bar" style={{ marginBottom: 8 }}>
            <div className="filter-pills" role="tablist" aria-label="Filter events by status">
              {FILTERS.map((f) => (
                <button
                  key={f.id}
                  type="button"
                  role="tab"
                  aria-selected={statusFilter === f.id}
                  className={`filter-pill${statusFilter === f.id ? ' filter-pill--active' : ''}`}
                  onClick={() => setStatusFilter(f.id)}
                >
                  <span>{f.label}</span>
                  <span className="filter-pill__count">{summary.byStatus[f.id]}</span>
                </button>
              ))}
            </div>
          </div>
        </>
      )}

      {loading && <p className="muted">Loading events…</p>}
      {error && <p className="alert alert--error" role="alert">{error.message}</p>}

      {events && (
        <>
          <h2 className="section-title">Upcoming and today</h2>
          {upcoming.length === 0 && <p className="muted">No upcoming events in this filter.</p>}
          <ul className="event-list">
            {upcoming.map((event, idx) => (
              <EventCard key={event.id} event={event} isOrganizer={isOrganizer} idx={idx} />
            ))}
          </ul>
          {past.length > 0 && (
            <>
              <h2 className="section-title">Ended</h2>
              <ul className="event-list">
                {past.map((event, idx) => (
                  <EventCard key={event.id} event={event} isOrganizer={isOrganizer} idx={idx} />
                ))}
              </ul>
            </>
          )}
        </>
      )}
    </section>
  )
}

function EventCard({ event, isOrganizer, idx }) {
  const status = STATUS[event.status]
  const pct = event.registered > 0 ? Math.min(100, Math.round((event.checkedIn / event.registered) * 100)) : 0

  return (
    <li className={`staff-event fade-up${event.ended ? ' event-card--ended' : ''}`} style={{ animationDelay: `${Math.min(idx * 50, 200)}ms` }}>
      <div className="staff-event__head">
        {event.date && <DateTile iso={event.date} />}
        <div className="event-card__body">
          <div className="event-card__top">
            <h3 className="event-card__title">{event.title}</h3>
            <span className="button-row">
              {event.today && <span className="pill pill--green">Today</span>}
              <span className={`pill pill--${status.tone}`}>{status.label}</span>
            </span>
          </div>
          <p className="event-card__meta">
            <span>{event.dateLabel}</span>
            <span>{event.timeLabel}</span>
          </p>
          <p className="event-card__venue" style={{ marginBottom: 0 }}>{event.venue}</p>
        </div>
      </div>

      <div className="progress-track" style={{ marginTop: 14 }} aria-hidden="true">
        <div className="progress-fill" style={{ width: `${pct}%` }} />
      </div>

      <div className="stats">
        <Stat value={event.capacity} label="Capacity" />
        <Stat value={event.registered} label="Confirmed" />
        <Stat value={event.waitlisted} label="Waitlisted" />
        <Stat value={event.cancelled} label="Cancelled" />
        <Stat value={event.checkedIn} label="Checked in" accent />
        <Stat value={event.noShows ?? '—'} label={event.started ? 'No-shows' : 'No-shows (after start)'} />
      </div>

      <div className="staff-event__foot">
        <div className="staff-event__actions">
          <Link to={`/staff/events/${event.id}/checkin`} className="button button--primary button--small">Check-in</Link>
          <Link to={`/staff/events/${event.id}/attendees`} className="button button--secondary button--small">Attendees</Link>
          {isOrganizer && (
            <Link to={`/staff/events/${event.id}/edit`} className="button button--secondary button--small">Edit</Link>
          )}
        </div>
      </div>
    </li>
  )
}

function Stat({ value, label, accent = false }) {
  return (
    <div className={`stat${accent ? ' stat--accent' : ''}`}>
      <span className="stat__value">{value}</span>
      <span className="stat__label">{label}</span>
    </div>
  )
}
