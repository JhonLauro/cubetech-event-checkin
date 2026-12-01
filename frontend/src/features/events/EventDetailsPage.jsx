import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useApi } from '../../shared/useApi.js'
import NotFoundPage from '../../shared/NotFoundPage.jsx'
import AvailabilityBadge from './AvailabilityBadge.jsx'
import DateTile from './DateTile.jsx'
import { eventThumbnail } from './eventMedia.js'
import { spotsText } from './eventText.js'

const DISABLED_LABELS = {
  FULL: 'Full',
  ENDED: 'Event has ended',
  CLOSED: 'Registration closed',
}

export default function EventDetailsPage() {
  const { eventId } = useParams()
  const { data: event, error, loading } = useApi(`/events/${eventId}`)
  const [shared, setShared] = useState(false)

  if (loading) return <p className="muted">Loading event…</p>
  if (error?.status === 404) return <NotFoundPage message="This event does not exist or is not open to the public." />
  if (error) return <p className="alert alert--error" role="alert">Could not load this event. Please try again.</p>

  const pct = event.capacity > 0 ? Math.min(100, Math.round((event.spotsTaken / event.capacity) * 100)) : 0
  const fillTone = pct >= 100 ? 'red' : pct >= 80 ? 'amber' : 'teal'

  async function handleShare() {
    try {
      await navigator.clipboard?.writeText(window.location.href)
      setShared(true)
      setTimeout(() => setShared(false), 2000)
    } catch {
      // Clipboard unavailable on insecure contexts
    }
  }

  return (
    <article className="event-details fade-up">
      <div className="page-head" style={{ marginBottom: 12 }}>
        <Link to="/" className="back-link" style={{ marginBottom: 0 }}>← All events</Link>
        <button type="button" className="button button--secondary button--small" onClick={handleShare}>
          {shared ? 'Link copied ✓' : 'Share event'}
        </button>
      </div>

      <div className="card event-detail-card">
        <img src={eventThumbnail(event.title)} alt="" className="event-detail-card__cover" />

        <div className="event-detail-card__body">
          <div className="event-detail-card__head">
            <DateTile iso={event.startsAt} />
            <div className="event-detail-card__title-wrap">
              <div className="event-card__top">
                <h1>{event.title}</h1>
                <AvailabilityBadge event={event} />
              </div>
              <p className="muted small" style={{ margin: '4px 0 0' }}>Free event · Cebu time (UTC+8)</p>
            </div>
          </div>

          <dl className="details-grid">
            <div className="details-grid__item">
              <dt>Date</dt>
              <dd>{event.dateLabel}</dd>
            </div>
            <div className="details-grid__item">
              <dt>Time</dt>
              <dd>{event.timeLabel} <span className="muted small">(Cebu time)</span></dd>
            </div>
            <div className="details-grid__item">
              <dt>Venue</dt>
              <dd>{event.venue}</dd>
            </div>
            <div className="details-grid__item">
              <dt>Availability</dt>
              <dd className={`event-card__spots--${event.availability.toLowerCase()}`}>
                {spotsText(event)}
              </dd>
              <div className="progress-track" style={{ marginTop: 8 }} aria-hidden="true">
                <div className={`progress-fill progress-fill--${fillTone}`} style={{ width: `${pct}%` }} />
              </div>
            </div>
          </dl>

          {event.description && (
            <div className="event-detail-card__about">
              <p className="eyebrow">About this event</p>
              <p className="event-details__description">{event.description}</p>
            </div>
          )}

          <div className="stack">
            {event.canRegister ? (
              <Link to={`/events/${event.id}/register`} className="button button--primary button--block">
                Register for this event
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
                <p className="muted small" style={{ margin: 0, textAlign: 'center' }}>
                  If a spot opens, staff will confirm people from the waitlist in order.
                </p>
              </>
            )}
          </div>
        </div>
      </div>
    </article>
  )
}
