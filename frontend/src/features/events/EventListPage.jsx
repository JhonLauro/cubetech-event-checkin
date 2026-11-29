import { Link } from 'react-router-dom'
import { useApi } from '../../shared/useApi.js'
import AvailabilityBadge from './AvailabilityBadge.jsx'
import DateTile from './DateTile.jsx'

export default function EventListPage() {
  const { data: events, error, loading } = useApi('/events')

  return (
    <section>
      <div className="hero">
        <span className="hero__eyebrow">Cebu · Free events</span>
        <h1>Find your next event</h1>
        <p>Register in a minute, get a QR ticket on your phone, and check in at the door.</p>
      </div>

      {loading && <p className="muted">Loading events…</p>}
      {error && <p className="alert alert--error" role="alert">Could not load events. Please try again.</p>}
      {events && events.length === 0 && <p className="muted">No events yet. Check back soon.</p>}

      {events && events.length > 0 && (
        <ul className="event-list">
          {events.map((event) => (
            <li key={event.id}>
              <Link
                to={`/events/${event.id}`}
                className={`event-card${event.availability === 'ENDED' ? ' event-card--ended' : ''}`}
              >
                <DateTile iso={event.startsAt} />
                <div className="event-card__body">
                  <div className="event-card__top">
                    <h2 className="event-card__title">{event.title}</h2>
                    <AvailabilityBadge event={event} />
                  </div>
                  <p className="event-card__meta">
                    <span>{event.dateLabel}</span>
                    <span>{event.timeLabel}</span>
                  </p>
                  <p className="event-card__venue">{event.venue}</p>
                </div>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
