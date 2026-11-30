import { Link } from 'react-router-dom'
import { useApi } from '../../shared/useApi.js'
import AvailabilityBadge from './AvailabilityBadge.jsx'
import DateTile from './DateTile.jsx'
import { spotsText } from './eventText.js'

function eventThumbnail(title = '') {
  const t = title.toLowerCase()
  if (t.includes('meetup') || t.includes('dev')) return '/events/cdm.jpg'
  if (t.includes('startup') || t.includes('night')) return '/events/csn.jpg'
  if (t.includes('cloud') || t.includes('summit')) return '/events/ccs.jpg'
  return '/events/default.jpg'
}

export default function EventListPage() {
  const { data: events, error, loading } = useApi('/events')

  return (
    <section>
      <div className="page-intro">
        <div className="page-intro__dots" aria-hidden="true" />
        <h1>Upcoming events <span className="page-intro__accent">in Cebu</span></h1>
        <p>Register in a minute, get a QR ticket, and show it at the door. Free to join.</p>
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
                <div className="event-card__main">
                  <DateTile iso={event.startsAt} />
                  <div className="event-card__body">
                    <div className="event-card__top">
                      <h2 className="event-card__title">{event.title}</h2>
                      <AvailabilityBadge event={event} />
                    </div>
                    <p className="event-card__meta">
                      <span>{event.timeLabel} <span className="muted">(Cebu time)</span></span>
                    </p>
                    <p className="event-card__venue">{event.venue}</p>
                    <p className={`event-card__spots event-card__spots--${event.availability.toLowerCase()}`}>
                      {spotsText(event)}
                      {event.availability === 'FULL' && <span className="muted"> · Waitlist open</span>}
                    </p>
                  </div>
                </div>
                <img
                  src={eventThumbnail(event.title)}
                  alt=""
                  className="event-card__thumb"
                  loading="lazy"
                />
              </Link>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
