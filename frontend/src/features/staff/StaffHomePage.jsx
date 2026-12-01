import { Link } from 'react-router-dom'
import { useApi } from '../../shared/useApi.js'
import DateTile from '../events/DateTile.jsx'
import { useAuth } from './authContext.js'

const STATUS = {
  DRAFT: { label: 'Draft', tone: 'grey' },
  PUBLISHED: { label: 'Published', tone: 'blue' },
  CLOSED: { label: 'Closed', tone: 'red' },
}

// Staff dashboard: each event with capacity, confirmed, waitlisted, cancelled, checked in and no-shows.
export default function StaffHomePage() {
  const { staff } = useAuth()
  const { data: events, error, loading } = useApi('/staff/events')
  const isOrganizer = staff.role === 'ORGANIZER'

  const upcoming = events?.filter((e) => !e.ended) ?? []
  const past = events?.filter((e) => e.ended) ?? []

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

      {loading && <p className="muted">Loading events…</p>}
      {error && <p className="alert alert--error" role="alert">{error.message}</p>}

      {events && (
        <>
          <h2 className="section-title">Upcoming and today</h2>
          {upcoming.length === 0 && <p className="muted">No upcoming events.</p>}
          <ul className="event-list">
            {upcoming.map((event) => <EventCard key={event.id} event={event} isOrganizer={isOrganizer} />)}
          </ul>
          {past.length > 0 && (
            <>
              <h2 className="section-title">Ended</h2>
              <ul className="event-list">
                {past.map((event) => <EventCard key={event.id} event={event} isOrganizer={isOrganizer} />)}
              </ul>
            </>
          )}
        </>
      )}
    </section>
  )
}

function EventCard({ event, isOrganizer }) {
  const status = STATUS[event.status]
  const pct = event.registered > 0 ? Math.min(100, Math.round((event.checkedIn / event.registered) * 100)) : 0

  return (
    <li className={`staff-event${event.ended ? ' event-card--ended' : ''}`}>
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
