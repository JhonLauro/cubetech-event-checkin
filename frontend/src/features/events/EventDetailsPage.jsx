import { Link, useParams } from 'react-router-dom'
import { useApi } from '../../shared/useApi.js'
import NotFoundPage from '../../shared/NotFoundPage.jsx'
import AvailabilityBadge from './AvailabilityBadge.jsx'
import { spotsText } from './eventText.js'

const DISABLED_LABELS = {
  FULL: 'Full',
  ENDED: 'Event has ended',
  CLOSED: 'Registration closed',
}

export default function EventDetailsPage() {
  const { eventId } = useParams()
  const { data: event, error, loading } = useApi(`/events/${eventId}`)

  if (loading) return <p className="muted">Loading event…</p>
  if (error?.status === 404) return <NotFoundPage message="This event does not exist or is not open to the public." />
  if (error) return <p className="alert alert--error" role="alert">Could not load this event. Please try again.</p>

  return (
    <article className="event-details">
      <Link to="/" className="back-link">← All events</Link>
      <h1>{event.title}</h1>
      <AvailabilityBadge event={event} />

      <dl className="details-list">
        <div>
          <dt>Date</dt>
          <dd>{event.dateLabel}</dd>
        </div>
        <div>
          <dt>Time</dt>
          <dd>{event.timeLabel}</dd>
        </div>
        <div>
          <dt>Venue</dt>
          <dd>{event.venue}</dd>
        </div>
        <div>
          <dt>Spots</dt>
          <dd>{spotsText(event)}</dd>
        </div>
      </dl>

      <p className="event-details__description">{event.description}</p>

      <div className="stack">
        {event.canRegister ? (
          <Link to={`/events/${event.id}/register`} className="button button--primary button--block">
            Register
          </Link>
        ) : (
          <button type="button" className="button button--primary button--block" disabled>
            {DISABLED_LABELS[event.availability]}
          </button>
        )}
        {event.canJoinWaitlist && (
          <>
            <Link to={`/events/${event.id}/register?waitlist=1`} className="button button--secondary button--block">
              Join the waitlist
            </Link>
            <p className="muted small">If a spot opens, staff will confirm people from the waitlist in order.</p>
          </>
        )}
      </div>
    </article>
  )
}
