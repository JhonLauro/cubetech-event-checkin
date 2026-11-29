import { Link } from 'react-router-dom'
import { useApi } from '../../shared/useApi.js'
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
          <h1>Dashboard</h1>
          <p className="muted" style={{ margin: 0 }}>
            Signed in as {staff.name} · {isOrganizer ? 'Organizer' : 'Door staff'}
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
  return (
    <li className={`staff-event${event.ended ? ' event-card--ended' : ''}`}>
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

      <div className="stats">
        <Stat value={event.capacity} label="Capacity" />
        <Stat value={event.registered} label="Confirmed" />
        <Stat value={event.waitlisted} label="Waitlisted" />
        <Stat value={event.cancelled} label="Cancelled" />
        <Stat value={event.checkedIn} label="Checked in" />
        <Stat value={event.noShows ?? '—'} label={event.started ? 'No-shows' : 'No-shows (after start)'} />
      </div>

      <div className="staff-event__actions">
        <Link to={`/staff/events/${event.id}/checkin`} className="button button--primary button--small">Check-in</Link>
        <Link to={`/staff/events/${event.id}/attendees`} className="button button--secondary button--small">Attendees</Link>
        {isOrganizer && (
          <Link to={`/staff/events/${event.id}/edit`} className="button button--secondary button--small">Edit</Link>
        )}
      </div>
    </li>
  )
}

function Stat({ value, label }) {
  return (
    <div className="stat">
      <span className="stat__value">{value}</span>
      <span className="stat__label">{label}</span>
    </div>
  )
}
